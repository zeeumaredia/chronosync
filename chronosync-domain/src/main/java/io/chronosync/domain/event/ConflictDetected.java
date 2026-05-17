package io.chronosync.domain.event;

import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.service.ConflictResolver;
import java.util.Objects;

/**
 * Domain event published when a conflict between two concurrent events is detected.
 *
 * <p>Carries the identifiers of both conflicting events and the resolution strategy
 * that was (or will be) applied, enabling audit trails and downstream reconciliation.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class ConflictDetected extends DomainEvent {

  private final EventId event1Id;
  private final EventId event2Id;
  private final ConflictResolver.ConflictResolutionStrategy strategyUsed;

  /**
   * Creates a {@code ConflictDetected} domain event.
   *
   * @param sourceNode node that detected the conflict
   * @param timestamp HLC timestamp at the moment of detection
   * @param event1Id identifier of the first conflicting event
   * @param event2Id identifier of the second conflicting event
   * @param strategyUsed resolution strategy applied to the conflict
   */
  public ConflictDetected(
      NodeId sourceNode,
      HLCTimestamp timestamp,
      EventId event1Id,
      EventId event2Id,
      ConflictResolver.ConflictResolutionStrategy strategyUsed) {
    super(timestamp, sourceNode);
    this.event1Id = Objects.requireNonNull(event1Id, "Event 1 ID cannot be null");
    this.event2Id = Objects.requireNonNull(event2Id, "Event 2 ID cannot be null");
    this.strategyUsed = Objects.requireNonNull(strategyUsed, "Strategy cannot be null");
  }

  @Override
  public String getEventType() {
    return "ConflictDetected";
  }

  /**
   * Returns the identifier of the first conflicting event.
   *
   * @return first event ID
   */
  public EventId getEvent1Id() {
    return event1Id;
  }

  /**
   * Returns the identifier of the second conflicting event.
   *
   * @return second event ID
   */
  public EventId getEvent2Id() {
    return event2Id;
  }

  /**
   * Returns the conflict resolution strategy that was applied.
   *
   * @return strategy used
   */
  public ConflictResolver.ConflictResolutionStrategy getStrategyUsed() {
    return strategyUsed;
  }
}
