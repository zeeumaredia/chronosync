package io.chronosync.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link HLCTimestamp}.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
class HLCTimestampTest {

  private static final String NODE_A = "aaaaaaaa-aaaa-4aaa-aaaa-aaaaaaaaaaaa";
  private static final String NODE_B = "bbbbbbbb-bbbb-4bbb-bbbb-bbbbbbbbbbbb";

  @Test
  void shouldOrderByPhysicalTime() {
    HLCTimestamp earlier = new HLCTimestamp(1000L, 0, NODE_A);
    HLCTimestamp later = new HLCTimestamp(2000L, 0, NODE_A);

    assertTrue(earlier.compareTo(later) < 0, "Earlier physical time should compare less");
    assertTrue(later.compareTo(earlier) > 0, "Later physical time should compare greater");
  }

  @Test
  void shouldOrderByLogicalWhenPhysicalEqual() {
    HLCTimestamp lowerLogical = new HLCTimestamp(1000L, 1, NODE_A);
    HLCTimestamp higherLogical = new HLCTimestamp(1000L, 5, NODE_A);

    assertTrue(
        lowerLogical.compareTo(higherLogical) < 0,
        "Lower logical counter should compare less when physical times are equal");
    assertTrue(
        higherLogical.compareTo(lowerLogical) > 0,
        "Higher logical counter should compare greater when physical times are equal");
  }

  @Test
  void shouldOrderByNodeIdWhenBothEqual() {
    HLCTimestamp tsA = new HLCTimestamp(1000L, 1, NODE_A);
    HLCTimestamp tsB = new HLCTimestamp(1000L, 1, NODE_B);

    // Lexicographic ordering: NODE_A ('a') < NODE_B ('b')
    assertTrue(
        tsA.compareTo(tsB) < 0,
        "Node-ID lexicographic ordering should break ties when physical and logical are equal");
  }

  @Test
  void shouldDetectHappenedBefore() {
    HLCTimestamp first = new HLCTimestamp(100L, 0, NODE_A);
    HLCTimestamp second = new HLCTimestamp(200L, 0, NODE_A);

    assertTrue(first.happenedBefore(second), "first should have happened before second");
    assertFalse(second.happenedBefore(first), "second should not have happened before first");
  }

  @Test
  void shouldDetectConcurrentEvents() {
    // Same physical time, different nodes — concurrent by definition in HLC
    HLCTimestamp tsA = new HLCTimestamp(1000L, 0, NODE_A);
    HLCTimestamp tsB = new HLCTimestamp(1000L, 0, NODE_B);

    assertTrue(tsA.isConcurrentWith(tsB), "Timestamps from different nodes at same physical time should be concurrent");
    assertTrue(tsB.isConcurrentWith(tsA), "isConcurrentWith should be symmetric");
  }

  @Test
  void shouldSerializeAndDeserializeToBytes() {
    HLCTimestamp original = new HLCTimestamp(System.currentTimeMillis(), 42, NODE_A);

    byte[] bytes = original.toBytes();
    HLCTimestamp restored = HLCTimestamp.fromBytes(bytes);

    assertEquals(original.getPhysical(), restored.getPhysical(), "Physical time must survive round-trip");
    assertEquals(original.getLogical(), restored.getLogical(), "Logical counter must survive round-trip");
  }
}
