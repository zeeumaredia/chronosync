package io.chronosync.domain.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Value Object containing event metadata for tracing and debugging.
 *
 * <p>Metadata includes correlation IDs, causation IDs, source service info,
 * and custom tags for observability.
 *
 * <p><b>Design Pattern:</b> Value Object (DDD), Builder Pattern
 * <p><b>SOLID:</b> Single Responsibility
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class EventMetadata {

  private final String correlationId;
  private final String causationId;
  private final NodeId sourceNode;
  private final Map<String, String> tags;

  private EventMetadata(Builder builder) {
    this.correlationId = builder.correlationId;
    this.causationId = builder.causationId;
    this.sourceNode = builder.sourceNode;
    this.tags = builder.tags != null ? Map.copyOf(builder.tags) : Map.of();
  }

  public static Builder builder() {
    return new Builder();
  }

  public static EventMetadata empty() {
    return new Builder().build();
  }

  public Optional<String> getCorrelationId() {
    return Optional.ofNullable(correlationId);
  }

  public Optional<String> getCausationId() {
    return Optional.ofNullable(causationId);
  }

  public Optional<NodeId> getSourceNode() {
    return Optional.ofNullable(sourceNode);
  }

  public Map<String, String> getTags() {
    return tags;
  }

  public Optional<String> getTag(String key) {
    return Optional.ofNullable(tags.get(key));
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof EventMetadata)) return false;
    EventMetadata that = (EventMetadata) o;
    return Objects.equals(correlationId, that.correlationId)
        && Objects.equals(causationId, that.causationId)
        && Objects.equals(sourceNode, that.sourceNode)
        && Objects.equals(tags, that.tags);
  }

  @Override
  public int hashCode() {
    return Objects.hash(correlationId, causationId, sourceNode, tags);
  }

  @Override
  public String toString() {
    return String.format(
        "EventMetadata{correlationId=%s, causationId=%s, sourceNode=%s, tags=%d}",
        correlationId, causationId, sourceNode, tags.size());
  }

  /** Builder for EventMetadata. */
  public static final class Builder {
    private String correlationId;
    private String causationId;
    private NodeId sourceNode;
    private Map<String, String> tags = new HashMap<>();

    private Builder() {}

    public Builder correlationId(String correlationId) {
      this.correlationId = correlationId;
      return this;
    }

    public Builder causationId(String causationId) {
      this.causationId = causationId;
      return this;
    }

    public Builder sourceNode(NodeId sourceNode) {
      this.sourceNode = sourceNode;
      return this;
    }

    public Builder tag(String key, String value) {
      this.tags.put(key, value);
      return this;
    }

    public Builder tags(Map<String, String> tags) {
      this.tags.putAll(tags);
      return this;
    }

    public EventMetadata build() {
      return new EventMetadata(this);
    }
  }
}
