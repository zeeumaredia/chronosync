package io.chronosync.application.dto;

import io.chronosync.domain.model.Event;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable Data Transfer Object for {@link Event}.
 *
 * <p>Carries event data across application boundaries without exposing the domain aggregate.
 * The payload is presented as a plain {@link Map} so that callers do not need to depend on
 * domain payload types.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class EventDto {

  private final String id;
  private final HLCTimestampDto timestamp;
  private final String type;
  private final Map<String, Object> payload;
  private final String correlationId;

  /**
   * Creates a new {@code EventDto}.
   *
   * @param id            event identifier string; must not be {@code null}
   * @param timestamp     HLC timestamp DTO; must not be {@code null}
   * @param type          event type name; must not be {@code null}
   * @param payload       event payload data (may be empty but not {@code null})
   * @param correlationId optional correlation identifier (may be {@code null})
   */
  public EventDto(
      String id,
      HLCTimestampDto timestamp,
      String type,
      Map<String, Object> payload,
      String correlationId) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.timestamp = Objects.requireNonNull(timestamp, "timestamp must not be null");
    this.type = Objects.requireNonNull(type, "type must not be null");
    this.payload = Collections.unmodifiableMap(
        Objects.requireNonNull(payload, "payload must not be null"));
    this.correlationId = correlationId;
  }

  /**
   * Creates an {@code EventDto} from a domain {@link Event}.
   *
   * @param domain the domain event; must not be {@code null}
   * @return corresponding DTO
   */
  public static EventDto from(Event domain) {
    Objects.requireNonNull(domain, "domain event must not be null");

    String correlationId = domain.getMetadata()
        .getCorrelationId()
        .orElse(null);

    return new EventDto(
        domain.getId().getValue(),
        HLCTimestampDto.from(domain.getTimestamp()),
        domain.getType().name(),
        domain.getPayload().getData(),
        correlationId);
  }

  /**
   * Returns the event identifier.
   *
   * @return event ID string
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the HLC timestamp at which the event was recorded.
   *
   * @return timestamp DTO
   */
  public HLCTimestampDto getTimestamp() {
    return timestamp;
  }

  /**
   * Returns the event type name.
   *
   * @return type string
   */
  public String getType() {
    return type;
  }

  /**
   * Returns an unmodifiable view of the event payload.
   *
   * @return payload map
   */
  public Map<String, Object> getPayload() {
    return payload;
  }

  /**
   * Returns the optional correlation identifier, or {@code null} if absent.
   *
   * @return correlation ID or {@code null}
   */
  public String getCorrelationId() {
    return correlationId;
  }

  @Override
  public String toString() {
    return String.format("EventDto{id=%s, timestamp=%s, type=%s}", id, timestamp, type);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof EventDto)) return false;
    EventDto that = (EventDto) o;
    return id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id);
  }
}
