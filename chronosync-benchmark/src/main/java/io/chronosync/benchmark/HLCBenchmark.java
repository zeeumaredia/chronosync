package io.chronosync.benchmark;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.infrastructure.clock.HybridLogicalClock;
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

import java.util.concurrent.TimeUnit;

/**
 * JMH micro-benchmarks for the {@link HybridLogicalClock} implementation.
 *
 * <p>Three operations are measured at throughput (operations per
 * microsecond) on a per-thread clock instance:
 * <ol>
 *   <li>{@link #benchmarkNow()} — cost of advancing the local HLC to the
 *       current wall-clock time.</li>
 *   <li>{@link #benchmarkUpdate()} — cost of merging a static remote
 *       timestamp into the local clock.</li>
 *   <li>{@link #benchmarkNowAndUpdate()} — combined cost of generating a
 *       local timestamp and immediately merging it back, exercising the
 *       self-merge code path.</li>
 * </ol>
 *
 * <p>Run with:
 * <pre>{@code
 * java -jar chronosync-benchmark/target/benchmarks.jar HLCBenchmark
 * }</pre>
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class HLCBenchmark {

    /** Per-thread clock instance under test. */
    private HybridLogicalClock clock;

    /**
     * A pre-built remote timestamp used as the argument to
     * {@link #benchmarkUpdate()} to avoid allocating inside the hot path.
     * Its physical component is set one second in the past so that the HLC
     * merge always advances the local clock.
     */
    private HLCTimestamp remoteTimestamp;

    /**
     * Initialises benchmark state before the first iteration.
     *
     * <p>A fresh {@link HybridLogicalClock} and a static remote
     * {@link HLCTimestamp} are created once per thread.</p>
     */
    @Setup
    public void setup() {
        clock = new HybridLogicalClock(NodeId.generate());
        remoteTimestamp = new HLCTimestamp(
                System.currentTimeMillis() - 1_000L,
                5,
                NodeId.generate().getValue());
    }

    /**
     * Measures the throughput of {@link HybridLogicalClock#now()}.
     *
     * <p>Each call advances the local clock to the current wall-clock time
     * and returns a new {@link HLCTimestamp}. This benchmark isolates the
     * cost of the CAS-loop that ensures monotonicity.</p>
     *
     * @return the generated timestamp (consumed by JMH to prevent
     *         dead-code elimination)
     */
    @Benchmark
    public HLCTimestamp benchmarkNow() {
        return clock.now();
    }

    /**
     * Measures the throughput of {@link HybridLogicalClock#update(HLCTimestamp)}
     * with a constant remote timestamp.
     *
     * <p>The remote timestamp is initialised one second behind the local
     * wall clock, so the merge always selects the local physical component
     * and increments the logical counter. This represents the typical
     * clock-synchronisation path in a cluster.</p>
     *
     * @return the updated timestamp (consumed by JMH to prevent
     *         dead-code elimination)
     */
    @Benchmark
    public HLCTimestamp benchmarkUpdate() {
        return clock.update(remoteTimestamp);
    }

    /**
     * Measures the combined throughput of a {@code now()} call followed
     * immediately by an {@code update()} with the result.
     *
     * <p>This exercises the self-merge code path and approximates the
     * pattern used by the {@code RecordEventUseCase} when it stamps and
     * then re-applies an event timestamp to advance the clock.</p>
     *
     * @return the final merged timestamp (consumed by JMH to prevent
     *         dead-code elimination)
     */
    @Benchmark
    public HLCTimestamp benchmarkNowAndUpdate() {
        HLCTimestamp local = clock.now();
        return clock.update(local);
    }
}
