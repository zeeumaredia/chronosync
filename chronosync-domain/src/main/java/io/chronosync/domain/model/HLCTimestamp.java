package io.chronosync.domain.model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Hybrid Logical Clock Timestamp
 *
 * <p>Combines physical time with logical counters to provide causally ordered timestamps
 * in distributed systems without requiring tight clock synchronization.
 *
 * <p>Format: (physical_time, logical_counter, node_id)
 * - physical_time: milliseconds since epoch (64-bit)
 * - logical_counter: monotonic counter (32-bit)
 * - node_id: globally unique node identifier (128-bit UUID as String)
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class HLCTimestamp implements Comparable<HLCTimestamp> {

  private final long physical;
  private final int logical;
  private final String nodeId;

  /**
   * Creates a new HLC timestamp.
   *
   * @param physical Physical timestamp in milliseconds since epoch
   * @param logical Logical counter
   * @param nodeId Globally unique node identifier
   */
  public HLCTimestamp(long physical, int logical, String nodeId) {
    if (physical < 0) {
      throw new IllegalArgumentException("Physical time cannot be negative");
    }
    if (logical < 0) {
      throw new IllegalArgumentException("Logical counter cannot be negative");
    }
    Objects.requireNonNull(nodeId, "Node ID cannot be null");
    
    this.physical = physical;
    this.logical = logical;
    this.nodeId = nodeId;
  }

  public long getPhysical() {
    return physical;
  }

  public int getLogical() {
    return logical;
  }

  public String getNodeId() {
    return nodeId;
  }

  /**
   * Compares this timestamp with another for ordering.
   *
   * <p>Ordering rules:
   * 1. Compare physical time first
   * 2. If equal, compare logical counter
   * 3. If still equal, compare node ID lexicographically
   *
   * @param other The timestamp to compare with
   * @return negative if this < other, 0 if equal, positive if this > other
   */
  @Override
  public int compareTo(HLCTimestamp other) {
    int physicalComparison = Long.compare(this.physical, other.physical);
    if (physicalComparison != 0) {
      return physicalComparison;
    }

    int logicalComparison = Integer.compare(this.logical, other.logical);
    if (logicalComparison != 0) {
      return logicalComparison;
    }

    return this.nodeId.compareTo(other.nodeId);
  }

  /**
   * Checks if this timestamp happened before another.
   *
   * @param other The timestamp to compare with
   * @return true if this timestamp happened before other
   */
  public boolean happenedBefore(HLCTimestamp other) {
    return this.compareTo(other) < 0;
  }

  /**
   * Checks if this timestamp happened after another.
   *
   * @param other The timestamp to compare with
   * @return true if this timestamp happened after other
   */
  public boolean happenedAfter(HLCTimestamp other) {
    return this.compareTo(other) > 0;
  }

  /**
   * Checks if two timestamps are concurrent (no causal relationship).
   *
   * @param other The timestamp to compare with
   * @return true if timestamps are concurrent
   */
  public boolean isConcurrentWith(HLCTimestamp other) {
    return !this.equals(other) 
        && this.physical == other.physical 
        && !this.nodeId.equals(other.nodeId);
  }

  /**
   * Serializes this timestamp to bytes.
   *
   * <p>Format: [8 bytes physical][4 bytes logical][16 bytes nodeId]
   *
   * @return byte array representation
   */
  public byte[] toBytes() {
    ByteBuffer buffer = ByteBuffer.allocate(28);
    buffer.putLong(physical);
    buffer.putInt(logical);
    
    byte[] nodeIdBytes = nodeId.getBytes(StandardCharsets.UTF_8);
    if (nodeIdBytes.length > 16) {
      // Truncate if too long
      buffer.put(nodeIdBytes, 0, 16);
    } else {
      // Pad if too short
      buffer.put(nodeIdBytes);
      for (int i = nodeIdBytes.length; i < 16; i++) {
        buffer.put((byte) 0);
      }
    }
    
    return buffer.array();
  }

  /**
   * Deserializes a timestamp from bytes.
   *
   * @param bytes byte array in the format from {@link #toBytes()}
   * @return reconstructed HLCTimestamp
   */
  public static HLCTimestamp fromBytes(byte[] bytes) {
    if (bytes.length != 28) {
      throw new IllegalArgumentException("Invalid byte array length: " + bytes.length);
    }

    ByteBuffer buffer = ByteBuffer.wrap(bytes);
    long physical = buffer.getLong();
    int logical = buffer.getInt();
    
    byte[] nodeIdBytes = new byte[16];
    buffer.get(nodeIdBytes);
    
    // Remove padding
    int actualLength = 16;
    for (int i = 15; i >= 0; i--) {
      if (nodeIdBytes[i] == 0) {
        actualLength = i;
      } else {
        break;
      }
    }
    
    String nodeId = new String(nodeIdBytes, 0, actualLength, StandardCharsets.UTF_8);
    
    return new HLCTimestamp(physical, logical, nodeId);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof HLCTimestamp)) return false;
    HLCTimestamp that = (HLCTimestamp) o;
    return physical == that.physical 
        && logical == that.logical 
        && nodeId.equals(that.nodeId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(physical, logical, nodeId);
  }

  @Override
  public String toString() {
    return String.format("HLC{pt=%d, l=%d, node=%s}", physical, logical, nodeId);
  }

  /**
   * Returns a human-readable representation with formatted timestamp.
   *
   * @return formatted string
   */
  public String toReadableString() {
    return String.format(
        "HLC{time=%s, logical=%d, node=%s}",
        java.time.Instant.ofEpochMilli(physical),
        logical,
        nodeId.substring(0, Math.min(8, nodeId.length()))
    );
  }
}
