package io.chronosync.infrastructure.gossip;

import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.service.ClockService;
import io.chronosync.infrastructure.grpc.GrpcClockSyncClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * SWIM (Scalable Weakly-consistent Infection-style Membership) protocol implementation.
 *
 * <p>Provides peer-to-peer cluster membership and clock synchronization via gossip. Each protocol
 * round picks {@value #GOSSIP_FANOUT} random alive members and performs a gRPC
 * {@code syncClock} call to exchange HLC timestamps. A separate task periodically promotes
 * alive-but-silent members to {@link ClusterMember.Status#SUSPECTED} once they have not sent a
 * heartbeat within {@value #SUSPICION_TIMEOUT_MS} ms.
 *
 * <h3>Thread safety</h3>
 * <p>The membership map is a {@link ConcurrentHashMap}. Individual {@link ClusterMember} fields
 * are {@code volatile}. The two scheduled tasks ({@link #runGossipRound()} and
 * {@link #checkSuspectedNodes()}) may therefore run concurrently with each other and with
 * external calls to {@link #addMember(ClusterMember)} and {@link #processMessage(GossipMessage)}
 * without additional locking.
 *
 * <h3>Clock-sync integration</h3>
 * <p>Outbound clock-sync RPCs are performed via {@link GrpcClockSyncClient}. Callers can inject
 * a {@link GrpcClockSyncClient} factory by subclassing or by providing the client directly;
 * the current implementation instantiates short-lived clients per gossip round.
 */
public final class SwimMembershipProtocol {

    private static final Logger LOG = Logger.getLogger(SwimMembershipProtocol.class.getName());

    /** Interval between gossip rounds. */
    private static final long PING_INTERVAL_MS = 1_000L;

    /**
     * Duration after which a member that has not sent a heartbeat is marked
     * {@link ClusterMember.Status#SUSPECTED}.
     */
    private static final long SUSPICION_TIMEOUT_MS = 5_000L;

    /** Number of randomly selected peers contacted per gossip round. */
    private static final int GOSSIP_FANOUT = 3;

    private final NodeId localNodeId;
    private final ClockService clockService;
    private final Map<NodeId, ClusterMember> members = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private volatile boolean running = false;

    /**
     * Creates a new {@code SwimMembershipProtocol} for the given local node.
     *
     * @param localNodeId  the ID of this node; must not be {@code null}
     * @param clockService the domain clock service used for timestamp exchange; must not be {@code null}
     */
    public SwimMembershipProtocol(NodeId localNodeId, ClockService clockService) {
        this.localNodeId = localNodeId;
        this.clockService = clockService;
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    /**
     * Starts the gossip protocol background tasks.
     *
     * <p>Schedules two recurring tasks:
     * <ol>
     *   <li>A gossip round every {@value #PING_INTERVAL_MS} ms that syncs clocks with random peers.</li>
     *   <li>A suspicion check every {@value #SUSPICION_TIMEOUT_MS} ms that marks silent members
     *       as {@link ClusterMember.Status#SUSPECTED}.</li>
     * </ol>
     * Calling {@code start()} while already running is a no-op.
     */
    public void start() {
        if (running) {
            return;
        }
        running = true;
        scheduler.scheduleAtFixedRate(this::runGossipRound,
                0, PING_INTERVAL_MS, TimeUnit.MILLISECONDS);
        scheduler.scheduleAtFixedRate(this::checkSuspectedNodes,
                0, SUSPICION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        LOG.info("SWIM membership protocol started for node " + localNodeId);
    }

    /**
     * Stops the gossip protocol by shutting down the background scheduler.
     *
     * <p>Initiates a graceful shutdown and does not wait for the scheduler to fully terminate.
     * In-flight gossip rounds may complete after this call returns.
     */
    public void stop() {
        running = false;
        scheduler.shutdown();
        LOG.info("SWIM membership protocol stopped for node " + localNodeId);
    }

    // -------------------------------------------------------------------------
    // Membership management
    // -------------------------------------------------------------------------

    /**
     * Adds a known peer to the membership table. If a member with the same
     * {@link ClusterMember#getNodeId() nodeId} already exists it is not replaced.
     *
     * @param member the peer to add; must not be {@code null}
     */
    public void addMember(ClusterMember member) {
        members.putIfAbsent(member.getNodeId(), member);
    }

    /**
     * Returns an immutable snapshot of all members currently in {@link ClusterMember.Status#ALIVE}
     * state.
     *
     * @return live snapshot of alive members; never {@code null}
     */
    public List<ClusterMember> getAliveMembers() {
        return members.values().stream()
                .filter(m -> m.getStatus() == ClusterMember.Status.ALIVE)
                .collect(Collectors.toList());
    }

    /**
     * Returns an immutable snapshot of all known members regardless of status.
     *
     * @return live snapshot of all members; never {@code null}
     */
    public List<ClusterMember> getAllMembers() {
        return List.copyOf(members.values());
    }

    // -------------------------------------------------------------------------
    // Message processing
    // -------------------------------------------------------------------------

    /**
     * Processes an incoming gossip message from a peer.
     *
     * <p>The following actions are taken for every message type:
     * <ol>
     *   <li>The local clock is updated with the sender's timestamp via
     *       {@link ClockService#update(io.chronosync.domain.model.HLCTimestamp)}.</li>
     *   <li>The sender's entry in the membership table (if present) is transitioned to
     *       {@link ClusterMember.Status#ALIVE} and its last-known timestamp is refreshed.</li>
     * </ol>
     * For {@link GossipMessage.Type#MEMBERSHIP_UPDATE} messages, unknown members carried in
     * {@link GossipMessage#getKnownMembers()} are merged into the local membership table.
     *
     * @param message the incoming gossip message; must not be {@code null}
     */
    public void processMessage(GossipMessage message) {
        // Update the local HLC from the sender's piggybacked timestamp.
        clockService.update(message.getSenderTimestamp());

        // Refresh the sender's status in our membership table.
        ClusterMember sender = members.get(message.getSenderNodeId());
        if (sender != null) {
            sender.markAlive(message.getSenderTimestamp());
        }

        // For membership updates, merge any previously unknown members.
        if (message.getType() == GossipMessage.Type.MEMBERSHIP_UPDATE) {
            for (ClusterMember m : message.getKnownMembers()) {
                members.putIfAbsent(m.getNodeId(), m);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Background tasks
    // -------------------------------------------------------------------------

    /**
     * Executes one gossip round: selects up to {@value #GOSSIP_FANOUT} alive peers at random and
     * performs a gRPC {@code syncClock} call to each. Clock updates received from peers are
     * applied to the local {@link ClockService} inside {@link GrpcClockSyncClient#syncClock}.
     */
    private void runGossipRound() {
        if (!running) {
            return;
        }

        List<ClusterMember> alive = getAliveMembers();
        if (alive.isEmpty()) {
            LOG.fine("Gossip round skipped — no alive peers known to " + localNodeId);
            return;
        }

        // Shuffle and take up to GOSSIP_FANOUT targets.
        List<ClusterMember> targets = new ArrayList<>(alive);
        Collections.shuffle(targets);
        List<ClusterMember> selected = targets.subList(0, Math.min(GOSSIP_FANOUT, targets.size()));

        for (ClusterMember target : selected) {
            try (GrpcClockSyncClient client = new GrpcClockSyncClient(target.getHost(), target.getPort())) {
                var localTs = clockService.now();
                var updatedTs = client.syncClock(localTs, localNodeId);
                // Apply the peer's merged timestamp back into our local clock.
                clockService.update(updatedTs);
                target.markAlive(updatedTs);
                LOG.fine("Gossip syncClock with " + target.getNodeId() + " succeeded; ts=" + updatedTs);
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Gossip syncClock with " + target.getNodeId() + " failed: " + e.getMessage(), e);
                // Do not immediately mark dead — let the suspicion checker handle timeout logic.
            }
        }
    }

    /**
     * Inspects all alive members and marks those whose last heartbeat exceeds
     * {@value #SUSPICION_TIMEOUT_MS} ms as {@link ClusterMember.Status#SUSPECTED}.
     */
    private void checkSuspectedNodes() {
        if (!running) {
            return;
        }

        long now = System.currentTimeMillis();
        members.values().forEach(member -> {
            if (member.getStatus() == ClusterMember.Status.ALIVE
                    && member.getLastHeartbeat() != null
                    && now - member.getLastHeartbeat().toEpochMilli() > SUSPICION_TIMEOUT_MS) {
                LOG.info("Marking member " + member.getNodeId() + " as SUSPECTED (no heartbeat for >"
                        + SUSPICION_TIMEOUT_MS + " ms)");
                member.markSuspected();
            }
        });
    }
}
