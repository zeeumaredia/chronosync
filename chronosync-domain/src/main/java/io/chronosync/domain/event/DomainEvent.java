package io.chronosync.domain.event;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Base class for all domain events.
 *
 * <p>Domain events represent things that have happened in the system.
 * They are immutable and carry all information needed to understand what occurred.
 *
 * <p><b>Design Pattern:</b> Domain Events (DDD), Template Method
 * <p><b>SOLID:</b> Single Responsibility, Open/Closed
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public abstract class DomainEvent {

  private final String eventId;
  private final HLCTimestamp hlcTimestamp;
  private final Instant occurredAt;
  private final NodeId sourceNode;

  protected DomainEvent(HLCTimestamp hlcTimestamp, NodeId sourceNode) {
    this.eventId = UUID.randomUUID().toString();
    this.hlcTimestamp = Objects.requireNonNull(hlcTimestamp, "HLC timestamp cannot be null");
    this.occurredAt = Instant.now();
    this.sourceNode = Objects.requireNonNull(sourceNode, "Source node cannot be null");
  }

  public String getEventId() {
    return eventId;
  }

  public HLCTimestamp getHlcTimestamp() {
    return hlcTimestamp;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public NodeId getSourceNode() {
    return sourceNode;
  }

  /**
   * Returns the event type name.
   *
   * @return event type
   */
  public abstract String getEventType();

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof DomainEvent)) return false;
    DomainEvent that = (DomainEvent) o;
    return eventId.equals(that.eventId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(eventId);
  }

  @Override
  public String toString() {
    return String.format(
        "%s{eventId=%s, timestamp=%s, source=%s}",
        getEventType(), eventId, hlcTimestamp, sourceNode.getShortForm());
  }
}
