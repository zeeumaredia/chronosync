package io.chronosync.presentation.rest;

import io.chronosync.application.dto.HLCTimestampDto;

/**
 * REST response DTO representing a Hybrid Logical Clock timestamp.
 *
 * <p>Mirrors the fields of {@link HLCTimestampDto} and provides a static
 * factory method to simplify conversion from application-layer objects.</p>
 */
public final class ClockResponse {

    /** Wall-clock component of the HLC timestamp (ms since epoch). */
    private final long physical;

    /** Logical counter component of the HLC timestamp. */
    private final int logical;

    /** Identifier of the node that owns this clock. */
    private final String nodeId;

    /**
     * Constructs a {@code ClockResponse} with all three HLC components.
     *
     * @param physical wall-clock time in milliseconds since the Unix epoch
     * @param logical  logical counter value
     * @param nodeId   identifier of the owning node
     */
    public ClockResponse(long physical, int logical, String nodeId) {
        this.physical = physical;
        this.logical = logical;
        this.nodeId = nodeId;
    }

    /**
     * Creates a {@code ClockResponse} from an application-layer
     * {@link HLCTimestampDto}.
     *
     * @param dto the application-layer timestamp DTO; must not be {@code null}
     * @return a new {@code ClockResponse} populated from {@code dto}
     */
    public static ClockResponse from(HLCTimestampDto dto) {
        return new ClockResponse(dto.getPhysical(), dto.getLogical(), dto.getNodeId());
    }

    /**
     * Returns the physical (wall-clock) component of the timestamp.
     *
     * @return milliseconds since the Unix epoch
     */
    public long getPhysical() {
        return physical;
    }

    /**
     * Returns the logical counter component of the timestamp.
     *
     * @return logical counter value
     */
    public int getLogical() {
        return logical;
    }

    /**
     * Returns the identifier of the node that owns this clock.
     *
     * @return node identifier string
     */
    public String getNodeId() {
        return nodeId;
    }

    @Override
    public String toString() {
        return "ClockResponse{physical=" + physical
                + ", logical=" + logical
                + ", nodeId='" + nodeId + "'}";
    }
}
