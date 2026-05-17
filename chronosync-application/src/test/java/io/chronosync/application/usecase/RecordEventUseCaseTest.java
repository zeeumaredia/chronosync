package io.chronosync.application.usecase;

import io.chronosync.application.dto.EventDto;
import io.chronosync.application.dto.RecordEventCommand;
import io.chronosync.application.port.DomainEventPublisher;
import io.chronosync.domain.event.DomainEvent;
import io.chronosync.domain.event.EventRecorded;
import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.repository.EventRepository;
import io.chronosync.domain.service.ClockService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link RecordEventUseCase}.
 *
 * <p>All dependencies are provided as hand-written in-memory stubs — no mocking framework
 * is used. This keeps the tests fast, portable, and free of compile-time annotation
 * processors.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
class RecordEventUseCaseTest {

  // -----------------------------------------------------------------------
  // Stubs
  // -----------------------------------------------------------------------

  /** In-memory stub for {@link ClockService}. */
  private static final ClockService CLOCK = new ClockService() {
    private HLCTimestamp current =
        new HLCTimestamp(System.currentTimeMillis(), 0, "550e8400-e29b-41d4-a716-446655440000");

    @Override
    public HLCTimestamp now() {
      return current;
    }

    @Override
    public HLCTimestamp update(HLCTimestamp remoteTimestamp) {
      current = remoteTimestamp;
      return current;
    }

    @Override
    public HLCTimestamp getCurrentTimestamp() {
      return current;
    }

    @Override
    public NodeId getNodeId() {
      return NodeId.of("550e8400-e29b-41d4-a716-446655440000");
    }

    @Override
    public boolean isWithinBounds(long referenceTimeMillis, long maxDriftMillis) {
      return true;
    }

    @Override
    public void reset(HLCTimestamp timestamp) {
      current = timestamp;
    }
  };

  /** In-memory stub for {@link EventRepository}. */
  private static class InMemoryEventRepository implements EventRepository {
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
      events.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));
      return events;
    }

    @Override
    public List<Event> findByTimestampRange(HLCTimestamp start, HLCTimestamp end) {
      List<Event> result = new ArrayList<>();
      for (Event e : store.values()) {
        HLCTimestamp ts = e.getTimestamp();
        if (!ts.happenedBefore(start) && !ts.happenedAfter(end)) {
          result.add(e);
        }
      }
      result.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));
      return result;
    }

    @Override
    public List<Event> findEventsAfter(HLCTimestamp timestamp, int limit) {
      List<Event> result = new ArrayList<>();
      for (Event e : store.values()) {
        if (e.getTimestamp().happenedAfter(timestamp)) {
          result.add(e);
        }
      }
      result.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));
      return result.size() <= limit ? result : result.subList(0, limit);
    }

    @Override
    public long count() {
      return store.size();
    }

    @Override
    public long deleteEventsBefore(HLCTimestamp timestamp) {
      List<String> toDelete = new ArrayList<>();
      for (Map.Entry<String, Event> entry : store.entrySet()) {
        if (entry.getValue().getTimestamp().happenedBefore(timestamp)) {
          toDelete.add(entry.getKey());
        }
      }
      toDelete.forEach(store::remove);
      return toDelete.size();
    }

    @Override
    public boolean exists(EventId id) {
      return store.containsKey(id.getValue());
    }

    /** Returns the number of events currently stored. */
    public int size() {
      return store.size();
    }
  }

  /** Capturing stub for {@link DomainEventPublisher}. */
  private static class CapturingPublisher implements DomainEventPublisher {
    private final List<DomainEvent> published = new ArrayList<>();

    @Override
    public void publish(DomainEvent event) {
      published.add(event);
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
      published.addAll(events);
    }

    /** Returns all events that have been published so far. */
    public List<DomainEvent> getPublished() {
      return published;
    }
  }

  // -----------------------------------------------------------------------
  // Test fixtures
  // -----------------------------------------------------------------------

  private InMemoryEventRepository repository;
  private CapturingPublisher publisher;
  private RecordEventUseCase useCase;

  @BeforeEach
  void setUp() {
    repository = new InMemoryEventRepository();
    publisher = new CapturingPublisher();
    useCase = new RecordEventUseCase(CLOCK, repository, publisher);
  }

  // -----------------------------------------------------------------------
  // Tests
  // -----------------------------------------------------------------------

  /**
   * Verifies that executing the use case with a valid command persists the event
   * and returns a non-null DTO with the expected field values.
   */
  @Test
  @DisplayName("shouldRecordEventAndReturnDto")
  void shouldRecordEventAndReturnDto() {
    RecordEventCommand command = RecordEventCommand.builder()
        .payload(Map.of("action", "user.login", "userId", "u-42"))
        .eventType("DOMAIN_EVENT")
        .build();

    EventDto dto = useCase.execute(command);

    assertNotNull(dto, "Returned DTO must not be null");
    assertNotNull(dto.getId(), "DTO id must not be null");
    assertFalse(dto.getId().isBlank(), "DTO id must not be blank");
    assertEquals("DOMAIN_EVENT", dto.getType(), "Event type must match");
    assertFalse(dto.getPayload().isEmpty(), "Payload must not be empty");
    assertEquals(1, repository.size(), "Exactly one event must be persisted");
  }

  /**
   * Verifies that after execution the publisher has received an {@link EventRecorded}
   * domain event carrying the same event ID as the returned DTO.
   */
  @Test
  @DisplayName("shouldPublishDomainEvents")
  void shouldPublishDomainEvents() {
    RecordEventCommand command = RecordEventCommand.builder()
        .payload(Map.of("key", "value"))
        .build();

    EventDto dto = useCase.execute(command);

    List<DomainEvent> published = publisher.getPublished();
    assertFalse(published.isEmpty(), "At least one domain event must be published");

    boolean hasEventRecorded = published.stream()
        .anyMatch(e -> e instanceof EventRecorded);
    assertTrue(hasEventRecorded, "An EventRecorded domain event must have been published");

    EventRecorded recorded = published.stream()
        .filter(e -> e instanceof EventRecorded)
        .map(e -> (EventRecorded) e)
        .findFirst()
        .orElseThrow();

    assertEquals(
        dto.getId(),
        recorded.getRecordedEventId().getValue(),
        "EventRecorded must reference the same event ID as the returned DTO");
  }

  /**
   * Verifies that the returned {@link EventDto} carries a non-null HLC timestamp.
   */
  @Test
  @DisplayName("shouldAssignHLCTimestamp")
  void shouldAssignHLCTimestamp() {
    RecordEventCommand command = RecordEventCommand.builder()
        .payload(Map.of("entity", "order", "orderId", "ord-99"))
        .correlationId("corr-abc-123")
        .build();

    EventDto dto = useCase.execute(command);

    assertNotNull(dto.getTimestamp(), "Timestamp DTO must not be null");
    assertTrue(dto.getTimestamp().getPhysical() > 0, "Physical time must be positive");
    assertNotNull(dto.getTimestamp().getNodeId(), "Node ID in timestamp must not be null");
    assertEquals(
        "corr-abc-123",
        dto.getCorrelationId(),
        "Correlation ID must be propagated to the DTO");
  }
}
