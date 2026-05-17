package io.chronosync.domain.event;

import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.EventType;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import java.util.Objects;

/**
 * Domain event published when a new {@link io.chronosync.domain.model.Event} is recorded.
 *
 * <p>Subscribers can use this event to replicate or react to new entries being
 * appended to the causally-ordered event log.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class EventRecorded extends DomainEvent {

  private final EventId eventId;
  private final EventType eventType;

  /**
   * Creates an {@code EventRecorded} domain event.
   *
   * @param sourceNode node that recorded the event
   * @param timestamp HLC timestamp at the time of recording
   * @param eventId identifier of the recorded event
   * @param eventType type of the recorded event
   */
  public EventRecorded(
      NodeId sourceNode, HLCTimestamp timestamp, EventId eventId, EventType eventType) {
    super(timestamp, sourceNode);
    this.eventId = Objects.requireNonNull(eventId, "Event ID cannot be null");
    this.eventType = Objects.requireNonNull(eventType, "Event type cannot be null");
  }

  @Override
  public String getEventType() {
    return "EventRecorded";
  }

  /**
   * Returns the identifier of the event that was recorded.
   *
   * @return recorded event ID
   */
  public EventId getRecordedEventId() {
    return eventId;
  }

  /**
   * Returns the type of the event that was recorded.
   *
   * @return recorded event type
   */
  public EventType getRecordedEventType() {
    return eventType;
  }
}
