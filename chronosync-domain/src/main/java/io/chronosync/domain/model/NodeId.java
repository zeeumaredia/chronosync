package io.chronosync.domain.model;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Value Object representing a globally unique node identifier.
 *
 * <p>Enforces immutability and validation rules for node identifiers.
 * A node ID must be a valid UUID v4 string.
 *
 * <p><b>Design Pattern:</b> Value Object (DDD)
 * <p><b>SOLID:</b> Single Responsibility - Encapsulates node identity validation
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class NodeId {

  private static final Pattern UUID_PATTERN =
      Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$");

  private final String value;

  private NodeId(String value) {
    this.value = value;
  }

  /**
   * Creates a NodeId from a string value.
   *
   * @param value UUID v4 string
   * @return NodeId instance
   * @throws IllegalArgumentException if value is not a valid UUID v4
   */
  public static NodeId of(String value) {
    Objects.requireNonNull(value, "Node ID cannot be null");
    
    String normalized = value.toLowerCase().trim();
    
    if (!UUID_PATTERN.matcher(normalized).matches()) {
      throw new IllegalArgumentException("Invalid node ID format. Must be UUID v4: " + value);
    }

    return new NodeId(normalized);
  }

  /**
   * Generates a new random NodeId.
   *
   * @return newly generated NodeId
   */
  public static NodeId generate() {
    return new NodeId(UUID.randomUUID().toString());
  }

  /**
   * Creates NodeId from UUID.
   *
   * @param uuid UUID instance
   * @return NodeId instance
   */
  public static NodeId fromUUID(UUID uuid) {
    Objects.requireNonNull(uuid, "UUID cannot be null");
    return new NodeId(uuid.toString());
  }

  public String getValue() {
    return value;
  }

  /**
   * Returns shortened version for display (first 8 characters).
   *
   * @return short representation
   */
  public String getShortForm() {
    return value.substring(0, 8);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof NodeId)) return false;
    NodeId nodeId = (NodeId) o;
    return value.equals(nodeId.value);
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
