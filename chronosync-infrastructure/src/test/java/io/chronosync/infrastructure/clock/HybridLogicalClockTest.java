package io.chronosync.infrastructure.clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.chronosync.domain.exception.ChronoSyncException;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link HybridLogicalClock}.
 *
 * <p>Covers correctness of the local-event algorithm, the remote-merge algorithm,
 * bounds checking, reset, and thread safety.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
class HybridLogicalClockTest {

  private NodeId nodeId;
  private HybridLogicalClock clock;

  @BeforeEach
  void setUp() {
    nodeId = NodeId.generate();
    clock  = new HybridLogicalClock(nodeId);
  }

  // -------------------------------------------------------------------------
  // now() — local event
  // -------------------------------------------------------------------------

  /**
   * Two consecutive {@link HybridLogicalClock#now()} calls must produce strictly
   * increasing timestamps.
   */
  @Test
  @DisplayName("now() produces monotonically increasing timestamps")
  void shouldGenerateMonotonicTimestamps() {
    HLCTimestamp ts1 = clock.now();
    HLCTimestamp ts2 = clock.now();

    assertTrue(ts1.happenedBefore(ts2),
        "First timestamp must be strictly before second: ts1=" + ts1 + ", ts2=" + ts2);
  }

  /**
   * 100 rapid successive {@link HybridLogicalClock#now()} calls on the same thread must all
   * produce timestamps in strictly increasing order, even when the wall clock does not advance.
   */
  @Test
  @DisplayName("now() increments logical counter when wall clock does not advance")
  void shouldIncrementLogicalForSameMillisecond() {
    List<HLCTimestamp> timestamps = new ArrayList<>(100);
    for (int i = 0; i < 100; i++) {
      timestamps.add(clock.now());
    }

    for (int i = 1; i < timestamps.size(); i++) {
      HLCTimestamp prev = timestamps.get(i - 1);
      HLCTimestamp curr = timestamps.get(i);
      assertTrue(prev.happenedBefore(curr),
          "Timestamp at index " + (i - 1) + " must be before index " + i
              + ": prev=" + prev + ", curr=" + curr);
    }
  }

  // -------------------------------------------------------------------------
  // update() — remote merge
  // -------------------------------------------------------------------------

  /**
   * When the remote physical time is 10 seconds ahead of local, the merged timestamp's
   * physical component must be at least as large as the remote's physical component.
   */
  @Test
  @DisplayName("update() adopts remote physical time when it is ahead of local")
  void shouldMergeRemoteTimestampAhead() {
    long localWall  = System.currentTimeMillis();
    long remotePt   = localWall + 10_000L; // 10 s ahead — within 60 s drift limit
    NodeId remoteId = NodeId.generate();
    HLCTimestamp remote = new HLCTimestamp(remotePt, 5, remoteId.getValue());

    HLCTimestamp merged = clock.update(remote);

    assertTrue(merged.getPhysical() >= remotePt,
        "Merged physical time must be >= remote physical time; got " + merged.getPhysical());
  }

  /**
   * When the remote timestamp is behind the local clock, the result's physical time
   * must equal the local physical time, and the logical counter must be incremented.
   */
  @Test
  @DisplayName("update() retains local physical time and bumps logical when remote is behind")
  void shouldMergeRemoteTimestampBehind() {
    // Advance local clock first.
    HLCTimestamp local = clock.now();
    long localPt       = local.getPhysical();

    // Remote is 30 seconds behind.
    NodeId remoteId = NodeId.generate();
    HLCTimestamp remote = new HLCTimestamp(localPt - 30_000L, 99, remoteId.getValue());

    HLCTimestamp merged = clock.update(remote);

    assertTrue(merged.getPhysical() >= localPt,
        "Merged physical time must be >= local physical time");
    // Logical counter for the merged result should be strictly greater than local's counter
    // when physical times are equal.
    if (merged.getPhysical() == localPt) {
      assertTrue(merged.getLogical() > local.getLogical(),
          "Logical counter must exceed local logical when physical times are equal");
    }
  }

  /**
   * When the remote physical time exceeds the local wall clock by more than 60 seconds,
   * {@link HybridLogicalClock#update(HLCTimestamp)} must throw
   * {@link ChronoSyncException} with error code {@code CLOCK_DRIFT}.
   */
  @Test
  @DisplayName("update() rejects remote timestamps with excessive forward drift")
  void shouldRejectExcessiveDrift() {
    long wall        = System.currentTimeMillis();
    long rogue       = wall + 120_000L; // 2 minutes ahead — exceeds 60 s limit
    NodeId remoteId  = NodeId.generate();
    HLCTimestamp remote = new HLCTimestamp(rogue, 0, remoteId.getValue());

    ChronoSyncException ex = assertThrows(
        ChronoSyncException.class,
        () -> clock.update(remote),
        "Expected CLOCK_DRIFT exception for excessive remote drift");

    assertEquals(ChronoSyncException.ErrorCode.CLOCK_DRIFT, ex.getErrorCode());
  }

  // -------------------------------------------------------------------------
  // isWithinBounds()
  // -------------------------------------------------------------------------

  /**
   * {@link HybridLogicalClock#isWithinBounds(long, long)} returns {@code true} when the
   * physical time is within the specified drift window.
   */
  @Test
  @DisplayName("isWithinBounds() returns true when drift is within tolerance")
  void shouldReportWithinBounds() {
    long ref      = clock.getCurrentTimestamp().getPhysical();
    long maxDrift = 5_000L; // 5 s

    assertTrue(clock.isWithinBounds(ref, maxDrift),
        "Clock should be within bounds of its own current physical time");
    assertTrue(clock.isWithinBounds(ref + maxDrift, maxDrift),
        "Clock should be within bounds at exactly +maxDrift");
    assertTrue(clock.isWithinBounds(ref - maxDrift, maxDrift),
        "Clock should be within bounds at exactly -maxDrift");
    assertFalse(clock.isWithinBounds(ref + maxDrift + 1, maxDrift),
        "Clock should NOT be within bounds when reference is maxDrift+1 ms ahead");
  }

  // -------------------------------------------------------------------------
  // reset()
  // -------------------------------------------------------------------------

  /**
   * {@link HybridLogicalClock#reset(HLCTimestamp)} must replace the physical time and
   * logical counter with the values from the supplied timestamp.
   */
  @Test
  @DisplayName("reset() sets the clock to the supplied timestamp")
  void shouldReset() {
    long targetPhysical = System.currentTimeMillis() - 5_000L; // 5 s in the past
    int  targetLogical  = 42;
    HLCTimestamp resetTarget = new HLCTimestamp(targetPhysical, targetLogical, nodeId.getValue());

    clock.reset(resetTarget);

    HLCTimestamp after = clock.getCurrentTimestamp();
    assertEquals(targetPhysical, after.getPhysical(),
        "Physical time after reset must equal target");
    assertEquals(targetLogical, after.getLogical(),
        "Logical counter after reset must equal target");
  }

  // -------------------------------------------------------------------------
  // Thread safety
  // -------------------------------------------------------------------------

  /**
   * 10 threads each calling {@link HybridLogicalClock#now()} 100 times concurrently must
   * produce 1 000 globally unique timestamps with no duplicates.
   */
  @Test
  @DisplayName("now() is thread-safe: 1000 concurrent calls yield 1000 unique timestamps")
  void shouldBeThreadSafe() throws Exception {
    int threads           = 10;
    int callsPerThread    = 100;
    int expectedTotal     = threads * callsPerThread;

    ExecutorService executor = Executors.newFixedThreadPool(threads);
    CountDownLatch  startGate = new CountDownLatch(1);
    List<Future<List<HLCTimestamp>>> futures = new ArrayList<>(threads);

    for (int t = 0; t < threads; t++) {
      futures.add(executor.submit(() -> {
        startGate.await(); // wait for all threads to be ready
        List<HLCTimestamp> results = new ArrayList<>(callsPerThread);
        for (int i = 0; i < callsPerThread; i++) {
          results.add(clock.now());
        }
        return results;
      }));
    }

    startGate.countDown(); // release all threads simultaneously
    executor.shutdown();

    Set<HLCTimestamp> allTimestamps = new HashSet<>(expectedTotal * 2);
    for (Future<List<HLCTimestamp>> future : futures) {
      allTimestamps.addAll(future.get());
    }

    assertEquals(expectedTotal, allTimestamps.size(),
        "All " + expectedTotal + " timestamps must be unique");
  }
}
