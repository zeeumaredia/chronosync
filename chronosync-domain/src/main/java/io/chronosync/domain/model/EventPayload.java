package io.chronosync.domain.model;

import java.util.Map;

/**
 * Interface for event payloads.
 *
 * <p>Different payload implementations can be provided based on event type.
 * Implementations must be immutable and serializable.
 *
 * <p><b>Design Pattern:</b> Strategy Pattern
 * <p><b>SOLID:</b> Interface Segregation, Dependency Inversion
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface EventPayload {

  /**
   * Returns the payload data as a map.
   *
   * @return immutable map of payload data
   */
  Map<String, Object> getData();

  /**
   * Validates the payload structure and content.
   *
   * @throws IllegalStateException if payload is invalid
   */
  void validate();

  /**
   * Returns the payload schema version.
   *
   * @return schema version
   */
  default String getSchemaVersion() {
    return "1.0.0";
  }

  /**
   * Simple implementation for generic JSON-like payloads.
   */
  final class SimplePayload implements EventPayload {
    private final Map<String, Object> data;

    private SimplePayload(Map<String, Object> data) {
      this.data = Map.copyOf(data); // Defensive copy - immutable
    }

    public static SimplePayload of(Map<String, Object> data) {
      return new SimplePayload(data);
    }

    public static SimplePayload empty() {
      return new SimplePayload(Map.of());
    }

    @Override
    public Map<String, Object> getData() {
      return data;
    }

    @Override
    public void validate() {
      // Simple payload - always valid
    }

    @Override
    public String toString() {
      return "SimplePayload{" + data + "}";
    }
  }
}
