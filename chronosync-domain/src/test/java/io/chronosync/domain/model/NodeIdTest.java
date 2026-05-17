package io.chronosync.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link NodeId}.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
class NodeIdTest {

  private static final String VALID_UUID_V4 = "550e8400-e29b-4d4c-a716-446655440000";

  @Test
  void shouldGenerateValidNodeId() {
    NodeId nodeId = NodeId.generate();

    assertNotNull(nodeId, "Generated NodeId must not be null");
    assertNotNull(nodeId.getValue(), "Generated NodeId value must not be null");
    assertFalse(nodeId.getValue().isEmpty(), "Generated NodeId value must not be empty");
  }

  @Test
  void shouldAcceptValidUuidV4() {
    NodeId nodeId = NodeId.of(VALID_UUID_V4);

    assertEquals(
        VALID_UUID_V4.toLowerCase(),
        nodeId.getValue(),
        "NodeId value should match the supplied UUID (normalised to lowercase)");
  }

  @Test
  void shouldRejectInvalidFormat() {
    assertThrows(
        IllegalArgumentException.class,
        () -> NodeId.of("not-a-valid-uuid"),
        "Non-UUID string should be rejected");

    assertThrows(
        IllegalArgumentException.class,
        () -> NodeId.of("550e8400-e29b-1d4c-a716-446655440000"),
        "UUID v1 (version digit != 4) should be rejected");
  }

  @Test
  void shouldRejectNull() {
    assertThrows(
        NullPointerException.class,
        () -> NodeId.of(null),
        "Null input should throw NullPointerException");
  }
}
