package io.chronosync.infrastructure.clock;

import io.chronosync.domain.event.ClockUpdated;
import io.chronosync.domain.exception.ChronoSyncException;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.service.ClockService;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lock-free implementation of the Hybrid Logical Clock (HLC) algorithm.
 *
 * <p>HLC combines physical and logical clocks to produce timestamps that satisfy:
 * <ul>
 *   <li>Causality: if event A causally precedes event B, then {@code ts(A) < ts(B)}</li>
 *   <li>Close to physical time: timestamps are always close to wall-clock time</li>
 *   <li>Monotonicity: timestamps are strictly increasing on a single node</li>
 * </ul>
 *
 * <p>Thread safety is achieved through {@link AtomicLong} / {@link AtomicInteger} and
 * compare-and-set (CAS) loops — no locks are used.
 *
 * <p>Reference: "Logical Physical Clocks and Consistent Snapshots in Globally Distributed
 * Databases", Kulkarni et al., 2014.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class HybridLogicalClock implements ClockService {

  /** Current maximum physical time observed by this node (milliseconds since epoch). */
  private final AtomicLong physicalTime;

  /** Logical counter used when physical time is unchanged. */
  private final AtomicInteger logicalCounter;

  /** The identity of this node. */
  private final NodeId nodeId;

  /**
   * Maximum allowed clock drift in milliseconds (60 seconds).
   *
   * <p>If a remote timestamp's physical component exceeds the local wall clock by more than
   * this threshold, the update is rejected to guard against rogue or misconfigured nodes.
   */
  private static final long MAX_DRIFT_MILLIS = 60_000L;

  /**
   * Creates a new {@code HybridLogicalClock} starting from the current wall-clock time.
   *
   * @param nodeId the globally unique identifier for this node; must not be {@code null}
   */
  public HybridLogicalClock(NodeId nodeId) {
    this.nodeId = Objects.requireNonNull(nodeId, "Node ID must not be null");
    this.physicalTime = new AtomicLong(System.currentTimeMillis());
    this.logicalCounter = new AtomicInteger(0);
  }

  /**
   * Creates a new {@code HybridLogicalClock} seeded from an existing timestamp.
   *
   * <p>Useful when restoring persisted clock state on restart.
   *
   * @param nodeId    the globally unique identifier for this node; must not be {@code null}
   * @param seedState the timestamp to seed physical time and logical counter from
   */
  public HybridLogicalClock(NodeId nodeId, HLCTimestamp seedState) {
    this.nodeId = Objects.requireNonNull(nodeId, "Node ID must not be null");
    Objects.requireNonNull(seedState, "Seed state must not be null");
    this.physicalTime = new AtomicLong(seedState.getPhysical());
    this.logicalCounter = new AtomicInteger(seedState.getLogical());
  }

  /**
   * Generates a new HLC timestamp for a local event.
   *
   * <p>Algorithm (lock-free CAS loop):
   * <ol>
   *   <li>Read the current wall clock ({@code wall}).</li>
   *   <li>If {@code wall > physicalTime}: advance {@code physicalTime} to {@code wall},
   *       reset {@code logicalCounter} to 0.</li>
   *   <li>Otherwise: increment {@code logicalCounter} by 1.</li>
   * </ol>
   *
   * <p>The CAS loop retries on contention so the result is always consistent.
   *
   * @return a new, causally-ordered {@link HLCTimestamp}
   * @throws ChronoSyncException with {@code CLOCK_DRIFT} if the logical counter would overflow
   */
  @Override
  public HLCTimestamp now() {
    while (true) {
      long wall = System.currentTimeMillis();
      long currentPt = physicalTime.get();
      int currentL = logicalCounter.get();

      if (wall > currentPt) {
        // Wall clock has advanced — try to adopt it and reset logical counter.
        if (physicalTime.compareAndSet(currentPt, wall)) {
          logicalCounter.set(0);
          return new HLCTimestamp(wall, 0, nodeId.getValue());
        }
        // Another thread won the CAS — retry from the top.
      } else {
        // Wall clock hasn't advanced — increment logical counter.
        int newL = currentL + 1;
        if (newL < 0) {
          throw new ChronoSyncException(
              ChronoSyncException.ErrorCode.CLOCK_DRIFT,
              "Logical counter overflow on node " + nodeId.getValue());
        }
        if (logicalCounter.compareAndSet(currentL, newL)) {
          return new HLCTimestamp(currentPt, newL, nodeId.getValue());
        }
        // Another thread won the CAS — retry from the top.
      }
    }
  }

  /**
   * Updates the local clock by merging a remote timestamp received from another node.
   *
   * <p>Algorithm:
   * <ol>
   *   <li>Compute {@code maxPt = max(physicalTime, remote.physical, wall)}.</li>
   *   <li>Determine the new logical counter based on which source produced {@code maxPt}.</li>
   *   <li>Persist both values with CAS; retry on contention.</li>
   * </ol>
   *
   * @param remoteTimestamp the {@link HLCTimestamp} received from a remote node
   * @return the new local {@link HLCTimestamp} after merging
   * @throws IllegalArgumentException if {@code remoteTimestamp} is {@code null}
   * @throws ChronoSyncException      with {@code CLOCK_DRIFT} if the remote physical time
   *                                  exceeds the local wall clock by more than
   *                                  {@value #MAX_DRIFT_MILLIS} ms
   */
  @Override
  public HLCTimestamp update(HLCTimestamp remoteTimestamp) {
    Objects.requireNonNull(remoteTimestamp, "Remote timestamp must not be null");

    long wall = System.currentTimeMillis();
    long remotePt = remoteTimestamp.getPhysical();
    int remoteL = remoteTimestamp.getLogical();

    // Guard against large forward drift from a rogue remote node.
    if (remotePt - wall > MAX_DRIFT_MILLIS) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.CLOCK_DRIFT,
          String.format(
              "Remote timestamp physical time %d is more than %d ms ahead of local wall clock %d",
              remotePt, MAX_DRIFT_MILLIS, wall));
    }

    while (true) {
      long currentPt = physicalTime.get();
      int currentL = logicalCounter.get();

      long maxPt = Math.max(Math.max(currentPt, remotePt), wall);

      int newL;
      if (maxPt == currentPt && maxPt == remotePt) {
        // Both local and remote share the max physical time — take the larger logical + 1.
        newL = Math.max(currentL, remoteL) + 1;
      } else if (maxPt == currentPt) {
        // Local physical time wins — increment local logical.
        newL = currentL + 1;
      } else if (maxPt == remotePt) {
        // Remote physical time wins — increment remote logical.
        newL = remoteL + 1;
      } else {
        // Wall clock is strictly ahead of both — reset logical to 0.
        newL = 0;
      }

      if (newL < 0) {
        throw new ChronoSyncException(
            ChronoSyncException.ErrorCode.CLOCK_DRIFT,
            "Logical counter overflow during remote update on node " + nodeId.getValue());
      }

      // Try to atomically update physicalTime first.
      if (physicalTime.compareAndSet(currentPt, maxPt)) {
        logicalCounter.set(newL);
        return new HLCTimestamp(maxPt, newL, nodeId.getValue());
      }
      // Another thread changed physicalTime concurrently — retry.
    }
  }

  /**
   * Returns the current HLC timestamp without advancing the clock.
   *
   * <p>This is a point-in-time snapshot; subsequent calls may return different values
   * if concurrent updates occur.
   *
   * @return current {@link HLCTimestamp}
   */
  @Override
  public HLCTimestamp getCurrentTimestamp() {
    return new HLCTimestamp(physicalTime.get(), logicalCounter.get(), nodeId.getValue());
  }

  /**
   * Returns the {@link NodeId} of this clock instance.
   *
   * @return node identifier; never {@code null}
   */
  @Override
  public NodeId getNodeId() {
    return nodeId;
  }

  /**
   * Checks whether the clock's physical time is within acceptable bounds of a reference time.
   *
   * @param referenceTimeMillis reference wall-clock time in milliseconds since epoch
   * @param maxDriftMillis      maximum allowed absolute drift in milliseconds
   * @return {@code true} if {@code |physicalTime - referenceTimeMillis| <= maxDriftMillis}
   */
  @Override
  public boolean isWithinBounds(long referenceTimeMillis, long maxDriftMillis) {
    return Math.abs(physicalTime.get() - referenceTimeMillis) <= maxDriftMillis;
  }

  /**
   * Forcibly resets the clock to the given timestamp.
   *
   * <p><b>WARNING:</b> This operation can break causality if the supplied timestamp is older
   * than timestamps already issued by this node. Call only during controlled administrative
   * procedures (e.g., disaster recovery).
   *
   * @param timestamp the timestamp to reset to; must not be {@code null}
   */
  @Override
  public void reset(HLCTimestamp timestamp) {
    Objects.requireNonNull(timestamp, "Reset timestamp must not be null");
    physicalTime.set(timestamp.getPhysical());
    logicalCounter.set(timestamp.getLogical());
  }

  @Override
  public String toString() {
    return String.format(
        "HybridLogicalClock{nodeId=%s, pt=%d, l=%d}",
        nodeId.getValue(), physicalTime.get(), logicalCounter.get());
  }
}
