package io.chronosync.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object representing a unique event identifier.
 *
 * <p><b>Design Pattern:</b> Value Object (DDD)
 * <p><b>SOLID:</b> Single Responsibility
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class EventId {

  private final String value;

  private EventId(String value) {
    this.value = value;
  }

  public static EventId of(String value) {
    Objects.requireNonNull(value, "Event ID cannot be null");
    if (value.trim().isEmpty()) {
      throw new IllegalArgumentException("Event ID cannot be empty");
    }
    return new EventId(value);
  }

  public static EventId generate() {
    return new EventId(UUID.randomUUID().toString());
  }

  public String getValue() {
    return value;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof EventId)) return false;
    EventId eventId = (EventId) o;
    return value.equals(eventId.value);
  }

  @Override
  public int hashCode() {
    return Objects.hash(value);
  }

  @Override
  public String toString() {
    return value;
  }
}
