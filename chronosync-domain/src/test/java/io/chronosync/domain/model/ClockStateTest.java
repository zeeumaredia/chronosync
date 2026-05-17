package io.chronosync.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ClockState}.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
class ClockStateTest {

  private static final NodeId NODE = NodeId.generate();
  private static final HLCTimestamp TS_1 = new HLCTimestamp(1000L, 0, NODE.getValue());
  private static final HLCTimestamp TS_2 = new HLCTimestamp(2000L, 1, NODE.getValue());

  @Test
  void shouldCreateClockState() {
    ClockState state = ClockState.of(NODE, TS_1);

    assertNotNull(state, "ClockState must not be null");
    assertEquals(NODE, state.getNodeId(), "NodeId should match");
    assertEquals(TS_1, state.getCurrentTimestamp(), "Timestamp should match");
    assertNotNull(state.getLastUpdated(), "lastUpdated must not be null");
  }

  @Test
  void shouldUpdateTimestamp() {
    ClockState original = ClockState.of(NODE, TS_1);
    ClockState updated = original.withUpdatedTimestamp(TS_2);

    // New instance reflects the updated timestamp
    assertEquals(TS_2, updated.getCurrentTimestamp(), "Updated state should carry the new timestamp");
    assertEquals(NODE, updated.getNodeId(), "NodeId should be preserved after update");

    // Original instance is unchanged (immutability)
    assertEquals(TS_1, original.getCurrentTimestamp(), "Original state must remain unchanged");
    assertNotSame(original, updated, "withUpdatedTimestamp must return a new instance");
  }
}
