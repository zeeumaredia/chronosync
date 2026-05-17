package io.chronosync.benchmark;

import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.EventPayload;
import io.chronosync.domain.model.EventType;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.repository.EventRepository;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * JMH micro-benchmarks for a {@link ConcurrentHashMap}-backed in-memory
 * {@link EventRepository} implementation.
 *
 * <p>Using an in-memory repository (rather than the RocksDB-backed
 * production implementation) keeps the benchmark module free of the
 * native-library infrastructure dependency and isolates the cost of the
 * pure-Java data-structure operations from disk I/O.
 *
 * <p>Two operations are measured at throughput (operations per
 * microsecond):
 * <ol>
 *   <li>{@link #benchmarkSave()} — cost of inserting a pre-built event into
 *       the concurrent map.</li>
 *   <li>{@link #benchmarkFindAllOrderedByTimestamp()} — cost of retrieving
 *       all stored events sorted by their HLC timestamp.</li>
 * </ol>
 *
 * <p>Run with:
 * <pre>{@code
 * java -jar chronosync-benchmark/target/benchmarks.jar EventRepositoryBenchmark
 * }</pre>
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class EventRepositoryBenchmark {

    /**
     * Minimal in-memory {@link EventRepository} backed by a
     * {@link ConcurrentHashMap}.
     *
     * <p>Only the operations exercised by the benchmarks are implemented.
     * The remaining interface methods throw
     * {@link UnsupportedOperationException} to keep the implementation
     * focused and easy to read.</p>
     */
    private static final class InMemoryEventRepository implements EventRepository {

        private final ConcurrentHashMap<String, Event> store = new ConcurrentHashMap<>();

        @Override
        public Event save(Event event) {
            store.put(event.getId().getValue(), event);
            return event;
        }

        @Override
        public Optional<Event> findById(EventId id) {
            return Optional.ofNullable(store.get(id.getValue()));
        }

        @Override
        public List<Event> findAllOrderedByTimestamp() {
            List<Event> events = new ArrayList<>(store.values());
            events.sort(Comparator.comparing(Event::getTimestamp));
            return Collections.unmodifiableList(events);
        }

        @Override
        public List<Event> findByTimestampRange(HLCTimestamp start, HLCTimestamp end) {
            return store.values().stream()
                    .filter(e -> !e.getTimestamp().happenedBefore(start)
                            && !end.happenedBefore(e.getTimestamp()))
                    .sorted(Comparator.comparing(Event::getTimestamp))
                    .collect(Collectors.toList());
        }

        @Override
        public List<Event> findEventsAfter(HLCTimestamp timestamp, int limit) {
            return store.values().stream()
                    .filter(e -> timestamp.happenedBefore(e.getTimestamp()))
                    .sorted(Comparator.comparing(Event::getTimestamp))
                    .limit(limit)
                    .collect(Collectors.toList());
        }

        @Override
        public long count() {
            return store.size();
        }

        @Override
        public long deleteEventsBefore(HLCTimestamp timestamp) {
            long removed = store.values().stream()
                    .filter(e -> e.getTimestamp().happenedBefore(timestamp))
                    .peek(e -> store.remove(e.getId().getValue()))
                    .count();
            return removed;
        }

        @Override
        public boolean exists(EventId id) {
            return store.containsKey(id.getValue());
        }
    }

    /** Repository under test — one instance per benchmark thread. */
    private InMemoryEventRepository repository;

    /**
     * A pre-built event reused across {@link #benchmarkSave()} iterations.
     * A fresh {@link EventId} is generated each iteration inside the method
     * to avoid overwriting the same key on every call.
     */
    private Event templateEvent;

    /**
     * Counter used to produce unique physical-clock offsets for each saved
     * event, preventing timestamp collisions that would distort sort
     * benchmarks.
     */
    private final AtomicInteger counter = new AtomicInteger(0);

    /** Node identity reused for all benchmark timestamps. */
    private NodeId nodeId;

    /**
     * Initialises benchmark state before the first iteration.
     *
     * <p>Pre-populates the repository with 1 000 events so that
     * {@link #benchmarkFindAllOrderedByTimestamp()} measures the sort
     * over a non-trivial dataset.</p>
     */
    @Setup
    public void setup() {
        nodeId = NodeId.generate();
        repository = new InMemoryEventRepository();

        // Pre-populate with 1 000 events for the find benchmark.
        long base = System.currentTimeMillis() - 1_000_000L;
        for (int i = 0; i < 1_000; i++) {
            Event e = Event.builder()
                    .id(EventId.generate())
                    .timestamp(new HLCTimestamp(base + i, i, nodeId.getValue()))
                    .type(EventType.DOMAIN_EVENT)
                    .payload(EventPayload.SimplePayload.of(
                            Map.of("index", i, "source", "setup")))
                    .build();
            repository.save(e);
        }

        // Build a template whose id is replaced in each save benchmark call.
        templateEvent = Event.builder()
                .id(EventId.generate())
                .timestamp(new HLCTimestamp(System.currentTimeMillis(), 0, nodeId.getValue()))
                .type(EventType.DOMAIN_EVENT)
                .payload(EventPayload.SimplePayload.of(Map.of("benchmark", "save")))
                .build();
    }

    /**
     * Measures the throughput of persisting a single event.
     *
     * <p>A new {@link EventId} is generated on every call so that each
     * invocation inserts a distinct key and the map does not simply
     * overwrite the same entry, which would short-circuit internal
     * resize logic.</p>
     *
     * @return the saved event (consumed by JMH to prevent dead-code
     *         elimination)
     */
    @Benchmark
    public Event benchmarkSave() {
        int seq = counter.incrementAndGet();
        Event event = Event.builder()
                .id(EventId.generate())
                .timestamp(new HLCTimestamp(
                        System.currentTimeMillis() + seq, seq, nodeId.getValue()))
                .type(EventType.DOMAIN_EVENT)
                .payload(EventPayload.SimplePayload.of(
                        Map.of("seq", seq)))
                .build();
        return repository.save(event);
    }

    /**
     * Measures the throughput of retrieving all stored events in causal
     * (HLC timestamp) order.
     *
     * <p>The repository is pre-populated with 1 000 events during
     * {@link #setup()}, providing a realistic sorting workload without
     * growing the dataset unboundedly across iterations.</p>
     *
     * @return the ordered event list (consumed by JMH to prevent dead-code
     *         elimination)
     */
    @Benchmark
    public List<Event> benchmarkFindAllOrderedByTimestamp() {
        return repository.findAllOrderedByTimestamp();
    }
}
