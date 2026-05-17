package io.chronosync.domain.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Value Object representing the current HLC state of a node.
 *
 * <p>Captures a snapshot of a node's clock at a point in time, combining
 * the node identity, its latest HLC timestamp, and the wall-clock instant
 * at which the state was last modified.
 *
 * <p><b>Design Pattern:</b> Value Object (DDD)
 * <p><b>SOLID:</b> Single Responsibility — encapsulates clock-state identity and
 * update semantics
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class ClockState {

  private final NodeId nodeId;
  private final HLCTimestamp currentTimestamp;
  private final Instant lastUpdated;

  private ClockState(NodeId nodeId, HLCTimestamp currentTimestamp, Instant lastUpdated) {
    this.nodeId = Objects.requireNonNull(nodeId, "Node ID cannot be null");
    this.currentTimestamp =
        Objects.requireNonNull(currentTimestamp, "Current timestamp cannot be null");
    this.lastUpdated = Objects.requireNonNull(lastUpdated, "Last updated cannot be null");
  }

  /**
   * Creates a new {@code ClockState} for the given node and timestamp.
   *
   * <p>{@code lastUpdated} is set to the current wall-clock instant.
   *
   * @param nodeId node that owns this clock state
   * @param currentTimestamp current HLC timestamp of the node
   * @return new ClockState instance
   */
  public static ClockState of(NodeId nodeId, HLCTimestamp currentTimestamp) {
    return new ClockState(nodeId, currentTimestamp, Instant.now());
  }

  /**
   * Returns a new {@code ClockState} with an updated HLC timestamp.
   *
   * <p>The original instance is unchanged (immutability preserved).
   * {@code lastUpdated} is refreshed to the current wall-clock instant.
   *
   * @param newTimestamp the updated HLC timestamp
   * @return new ClockState with the updated timestamp
   */
  public ClockState withUpdatedTimestamp(HLCTimestamp newTimestamp) {
    Objects.requireNonNull(newTimestamp, "New timestamp cannot be null");
    return new ClockState(this.nodeId, newTimestamp, Instant.now());
  }

  /**
   * Returns the node identifier that owns this clock state.
   *
   * @return node ID
   */
  public NodeId getNodeId() {
    return nodeId;
  }

  /**
   * Returns the current HLC timestamp held by this state.
   *
   * @return current HLC timestamp
   */
  public HLCTimestamp getCurrentTimestamp() {
    return currentTimestamp;
  }

  /**
   * Returns the wall-clock instant at which this state was last updated.
   *
   * @return last-updated instant
   */
  public Instant getLastUpdated() {
    return lastUpdated;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof ClockState)) return false;
    ClockState that = (ClockState) o;
    return nodeId.equals(that.nodeId)
        && currentTimestamp.equals(that.currentTimestamp)
        && lastUpdated.equals(that.lastUpdated);
  }

  @Override
  public int hashCode() {
    return Objects.hash(nodeId, currentTimestamp, lastUpdated);
  }

  @Override
  public String toString() {
    return String.format(
        "ClockState{nodeId=%s, timestamp=%s, lastUpdated=%s}",
        nodeId, currentTimestamp, lastUpdated);
  }
}
