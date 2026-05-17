package io.chronosync.infrastructure.gossip;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable value object representing a single message exchanged by the SWIM gossip protocol.
 *
 * <p>Messages carry the sender's identity and current HLC timestamp on every exchange so that
 * receivers can perform clock synchronization as a side-effect of normal membership traffic.
 * The {@link Type#MEMBERSHIP_UPDATE} variant additionally carries a snapshot of members known
 * to the sender, enabling epidemic-style membership propagation.
 *
 * <p>Instances are created exclusively via the static factory methods:
 * <ul>
 *   <li>{@link #ping(NodeId, HLCTimestamp)} — liveness probe</li>
 *   <li>{@link #pingAck(NodeId, HLCTimestamp)} — liveness acknowledgement</li>
 *   <li>{@link #syncClock(NodeId, HLCTimestamp)} — explicit clock-sync request</li>
 *   <li>{@link #membershipUpdate(NodeId, HLCTimestamp, List)} — membership gossip</li>
 * </ul>
 */
public final class GossipMessage {

    /** Discriminator for the gossip message payload. */
    public enum Type {
        /** Liveness probe sent to a randomly selected peer. */
        PING,
        /** Acknowledgement sent in response to a {@link #PING}. */
        PING_ACK,
        /** Explicit request to exchange and merge HLC timestamps. */
        SYNC_CLOCK,
        /** Piggybacks the sender's known member list to propagate membership changes. */
        MEMBERSHIP_UPDATE
    }

    private final Type type;
    private final NodeId senderNodeId;
    private final HLCTimestamp senderTimestamp;
    private final List<ClusterMember> knownMembers;

    private GossipMessage(Type type, NodeId senderNodeId, HLCTimestamp senderTimestamp,
                          List<ClusterMember> knownMembers) {
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.senderNodeId = Objects.requireNonNull(senderNodeId, "senderNodeId must not be null");
        this.senderTimestamp = Objects.requireNonNull(senderTimestamp, "senderTimestamp must not be null");
        this.knownMembers = Collections.unmodifiableList(
                Objects.requireNonNull(knownMembers, "knownMembers must not be null"));
    }

    // -------------------------------------------------------------------------
    // Static factory methods
    // -------------------------------------------------------------------------

    /**
     * Creates a {@link Type#PING} liveness probe from the given sender.
     *
     * @param senderNodeId    the ID of the sending node; must not be {@code null}
     * @param senderTimestamp the sender's current HLC timestamp; must not be {@code null}
     * @return a new {@code GossipMessage} of type {@link Type#PING}
     */
    public static GossipMessage ping(NodeId senderNodeId, HLCTimestamp senderTimestamp) {
        return new GossipMessage(Type.PING, senderNodeId, senderTimestamp, Collections.emptyList());
    }

    /**
     * Creates a {@link Type#PING_ACK} acknowledgement from the given sender.
     *
     * @param senderNodeId    the ID of the sending node; must not be {@code null}
     * @param senderTimestamp the sender's current HLC timestamp; must not be {@code null}
     * @return a new {@code GossipMessage} of type {@link Type#PING_ACK}
     */
    public static GossipMessage pingAck(NodeId senderNodeId, HLCTimestamp senderTimestamp) {
        return new GossipMessage(Type.PING_ACK, senderNodeId, senderTimestamp, Collections.emptyList());
    }

    /**
     * Creates a {@link Type#SYNC_CLOCK} message for an explicit clock-sync exchange.
     *
     * @param senderNodeId    the ID of the sending node; must not be {@code null}
     * @param senderTimestamp the sender's current HLC timestamp; must not be {@code null}
     * @return a new {@code GossipMessage} of type {@link Type#SYNC_CLOCK}
     */
    public static GossipMessage syncClock(NodeId senderNodeId, HLCTimestamp senderTimestamp) {
        return new GossipMessage(Type.SYNC_CLOCK, senderNodeId, senderTimestamp, Collections.emptyList());
    }

    /**
     * Creates a {@link Type#MEMBERSHIP_UPDATE} message carrying the sender's view of the cluster.
     *
     * @param senderNodeId    the ID of the sending node; must not be {@code null}
     * @param senderTimestamp the sender's current HLC timestamp; must not be {@code null}
     * @param knownMembers    the sender's current known member list; must not be {@code null}
     * @return a new {@code GossipMessage} of type {@link Type#MEMBERSHIP_UPDATE}
     */
    public static GossipMessage membershipUpdate(NodeId senderNodeId, HLCTimestamp senderTimestamp,
                                                  List<ClusterMember> knownMembers) {
        return new GossipMessage(Type.MEMBERSHIP_UPDATE, senderNodeId, senderTimestamp, knownMembers);
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    /** Returns the message type. */
    public Type getType() {
        return type;
    }

    /** Returns the ID of the node that sent this message. */
    public NodeId getSenderNodeId() {
        return senderNodeId;
    }

    /** Returns the HLC timestamp of the sender at the time the message was created. */
    public HLCTimestamp getSenderTimestamp() {
        return senderTimestamp;
    }

    /**
     * Returns the list of cluster members known to the sender. Non-empty only for
     * {@link Type#MEMBERSHIP_UPDATE} messages; returns an empty list for all other types.
     */
    public List<ClusterMember> getKnownMembers() {
        return knownMembers;
    }

    @Override
    public String toString() {
        return "GossipMessage{type=" + type + ", sender=" + senderNodeId
                + ", ts=" + senderTimestamp + ", members=" + knownMembers.size() + "}";
    }
}
