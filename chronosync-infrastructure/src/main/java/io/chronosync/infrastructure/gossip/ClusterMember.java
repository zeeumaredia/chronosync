package io.chronosync.infrastructure.gossip;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;

import java.time.Instant;
import java.util.Objects;

/**
 * Value object representing a node participating in the ChronoSync cluster.
 *
 * <p>A {@code ClusterMember} tracks everything the local node knows about a remote peer:
 * its network address, current {@link Status}, the last HLC timestamp received from it, and
 * the wall-clock instant of the last heartbeat. Status transitions follow the SWIM protocol:
 * {@code ALIVE} → {@code SUSPECTED} (on heartbeat timeout) → {@code DEAD} (on suspicion timeout).
 *
 * <p>All mutable fields are {@code volatile} so that gossip-protocol threads can read them
 * without explicit synchronization while still seeing up-to-date values after a status
 * transition.
 */
public final class ClusterMember {

    /** Liveness status of a cluster member as seen by the local node. */
    public enum Status {
        /** The member is reachable and sending heartbeats. */
        ALIVE,
        /** The member has not sent a heartbeat within the suspicion window; may be faulty. */
        SUSPECTED,
        /** The member has been confirmed unreachable and is removed from active membership. */
        DEAD
    }

    private final NodeId nodeId;
    private final String host;
    private final int port;
    private volatile Status status;
    private volatile HLCTimestamp lastKnownTimestamp;
    private volatile Instant lastHeartbeat;

    /**
     * Creates a new {@code ClusterMember} with initial status {@link Status#ALIVE}.
     *
     * @param nodeId the unique identifier of the remote node; must not be {@code null}
     * @param host   the hostname or IP address of the remote node; must not be {@code null}
     * @param port   the gRPC port of the remote node; must be in [1, 65535]
     */
    public ClusterMember(NodeId nodeId, String host, int port) {
        this.nodeId = Objects.requireNonNull(nodeId, "nodeId must not be null");
        this.host = Objects.requireNonNull(host, "host must not be null");
        this.port = port;
        this.status = Status.ALIVE;
        this.lastHeartbeat = Instant.now();
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    /** Returns the unique identifier of this member. */
    public NodeId getNodeId() {
        return nodeId;
    }

    /** Returns the hostname or IP address of this member. */
    public String getHost() {
        return host;
    }

    /** Returns the gRPC port of this member. */
    public int getPort() {
        return port;
    }

    /** Returns the current liveness status of this member. */
    public Status getStatus() {
        return status;
    }

    /**
     * Returns the last HLC timestamp received from this member, or {@code null} if no timestamp
     * has been recorded yet.
     */
    public HLCTimestamp getLastKnownTimestamp() {
        return lastKnownTimestamp;
    }

    /**
     * Returns the wall-clock instant at which the last heartbeat was received from this member,
     * or {@code null} if no heartbeat has been recorded yet.
     */
    public Instant getLastHeartbeat() {
        return lastHeartbeat;
    }

    // -------------------------------------------------------------------------
    // Status transitions
    // -------------------------------------------------------------------------

    /**
     * Marks this member as {@link Status#ALIVE}, records the supplied timestamp, and refreshes
     * the last-heartbeat instant to now.
     *
     * @param timestamp the HLC timestamp received in the heartbeat; must not be {@code null}
     */
    public void markAlive(HLCTimestamp timestamp) {
        this.lastKnownTimestamp = Objects.requireNonNull(timestamp, "timestamp must not be null");
        this.lastHeartbeat = Instant.now();
        this.status = Status.ALIVE;
    }

    /**
     * Transitions this member to {@link Status#SUSPECTED}. The last-heartbeat instant is
     * intentionally left unchanged so that suspicion-timeout logic can measure elapsed time.
     */
    public void markSuspected() {
        this.status = Status.SUSPECTED;
    }

    /**
     * Transitions this member to {@link Status#DEAD}. Once dead, the member will be excluded
     * from gossip rounds and clock-sync operations.
     */
    public void markDead() {
        this.status = Status.DEAD;
    }

    // -------------------------------------------------------------------------
    // equals / hashCode — identity is solely the nodeId
    // -------------------------------------------------------------------------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClusterMember)) return false;
        ClusterMember other = (ClusterMember) o;
        return nodeId.equals(other.nodeId);
    }

    @Override
    public int hashCode() {
        return nodeId.hashCode();
    }

    @Override
    public String toString() {
        return "ClusterMember{nodeId=" + nodeId + ", host=" + host + ":" + port
                + ", status=" + status + "}";
    }
}
