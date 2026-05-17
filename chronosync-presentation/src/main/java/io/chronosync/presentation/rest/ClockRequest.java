package io.chronosync.presentation.rest;

/**
 * REST request DTO for clock synchronisation operations.
 *
 * <p>Carries the three components of a Hybrid Logical Clock timestamp
 * received from a remote peer: the physical wall-clock time (milliseconds
 * since the Unix epoch), the logical counter, and the originating node
 * identifier.</p>
 */
public final class ClockRequest {

    /** Wall-clock component of the remote HLC timestamp (ms since epoch). */
    private final long physical;

    /** Logical counter component of the remote HLC timestamp. */
    private final int logical;

    /** Identifier of the node that produced the remote timestamp. */
    private final String nodeId;

    /**
     * Constructs a {@code ClockRequest} with all three HLC components.
     *
     * @param physical wall-clock time in milliseconds since the Unix epoch
     * @param logical  logical counter value
     * @param nodeId   identifier of the originating node
     */
    public ClockRequest(long physical, int logical, String nodeId) {
        this.physical = physical;
        this.logical = logical;
        this.nodeId = nodeId;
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
     * Returns the identifier of the node that produced the timestamp.
     *
     * @return node identifier string
     */
    public String getNodeId() {
        return nodeId;
    }

    @Override
    public String toString() {
        return "ClockRequest{physical=" + physical
                + ", logical=" + logical
                + ", nodeId='" + nodeId + "'}";
    }
}
