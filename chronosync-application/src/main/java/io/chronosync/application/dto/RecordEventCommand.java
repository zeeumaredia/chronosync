package io.chronosync.application.dto;

import io.chronosync.domain.exception.ChronoSyncException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Command DTO for recording a new event in the system.
 *
 * <p>Constructed exclusively through the nested {@link Builder} to enforce
 * validation at build time. All fields are immutable after construction.
 *
 * <p>Usage:
 * <pre>{@code
 * RecordEventCommand cmd = RecordEventCommand.builder()
 *     .payload(Map.of("key", "value"))
 *     .eventType("DOMAIN_EVENT")
 *     .correlationId("corr-id-123")
 *     .build();
 * }</pre>
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class RecordEventCommand {

  private final Map<String, Object> payload;
  private final String eventType;
  private final String correlationId;
  private final String causationId;

  private RecordEventCommand(Builder builder) {
    this.payload = Collections.unmodifiableMap(new HashMap<>(builder.payload));
    this.eventType = builder.eventType;
    this.correlationId = builder.correlationId;
    this.causationId = builder.causationId;
  }

  /**
   * Returns a new {@link Builder} instance.
   *
   * @return builder
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Returns the payload data map.
   *
   * @return unmodifiable payload map
   */
  public Map<String, Object> getPayload() {
    return payload;
  }

  /**
   * Returns the event type name.
   *
   * <p>Defaults to {@code "DOMAIN_EVENT"} when not set explicitly.
   *
   * @return event type string
   */
  public String getEventType() {
    return eventType;
  }

  /**
   * Returns the optional correlation identifier, or {@code null} if not provided.
   *
   * @return correlation ID or {@code null}
   */
  public String getCorrelationId() {
    return correlationId;
  }

  /**
   * Returns the optional causation identifier, or {@code null} if not provided.
   *
   * @return causation ID or {@code null}
   */
  public String getCausationId() {
    return causationId;
  }

  @Override
  public String toString() {
    return String.format(
        "RecordEventCommand{eventType=%s, correlationId=%s, causationId=%s, payloadSize=%d}",
        eventType, correlationId, causationId, payload.size());
  }

  /**
   * Builder for {@link RecordEventCommand}.
   *
   * <p>The {@link #build()} method validates that {@code payload} is neither
   * {@code null} nor empty before constructing the command.
   */
  public static final class Builder {

    private Map<String, Object> payload;
    private String eventType = "DOMAIN_EVENT";
    private String correlationId;
    private String causationId;

    private Builder() {}

    /**
     * Sets the event payload.
     *
     * @param payload non-null, non-empty map of payload data
     * @return this builder
     */
    public Builder payload(Map<String, Object> payload) {
      this.payload = payload;
      return this;
    }

    /**
     * Sets the event type name.
     *
     * @param eventType event type; defaults to {@code "DOMAIN_EVENT"} if not called
     * @return this builder
     */
    public Builder eventType(String eventType) {
      this.eventType = eventType;
      return this;
    }

    /**
     * Sets the correlation identifier.
     *
     * @param correlationId optional correlation ID (nullable)
     * @return this builder
     */
    public Builder correlationId(String correlationId) {
      this.correlationId = correlationId;
      return this;
    }

    /**
     * Sets the causation identifier.
     *
     * @param causationId optional causation ID (nullable)
     * @return this builder
     */
    public Builder causationId(String causationId) {
      this.causationId = causationId;
      return this;
    }

    /**
     * Builds and validates the {@link RecordEventCommand}.
     *
     * @return validated command instance
     * @throws ChronoSyncException with {@code VALIDATION_ERROR} if payload is null or empty
     */
    public RecordEventCommand build() {
      if (payload == null || payload.isEmpty()) {
        throw new ChronoSyncException(
            ChronoSyncException.ErrorCode.VALIDATION_ERROR,
            "RecordEventCommand payload must not be null or empty");
      }
      Objects.requireNonNull(eventType, "eventType must not be null");
      return new RecordEventCommand(this);
    }
  }
}
