package io.chronosync.infrastructure.grpc;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.infrastructure.grpc.proto.ClockSyncRequest;
import io.chronosync.infrastructure.grpc.proto.ClockSyncServiceGrpc;
import io.chronosync.infrastructure.grpc.proto.Empty;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import java.util.concurrent.TimeUnit;

/**
 * gRPC client for invoking {@code ClockSyncService} on a remote peer node.
 *
 * <p>Uses a blocking stub so that callers receive synchronous results suitable for integration
 * into the gossip protocol's clock-sync rounds. Implements {@link AutoCloseable} to allow
 * use in try-with-resources blocks; closing shuts down the underlying {@link ManagedChannel}
 * with a 5-second grace period.
 *
 * <p>Example usage:
 * <pre>{@code
 * try (GrpcClockSyncClient client = new GrpcClockSyncClient("peer-host", 9090)) {
 *     HLCTimestamp synced = client.syncClock(localTs, localNodeId);
 * }
 * }</pre>
 */
public final class GrpcClockSyncClient implements AutoCloseable {

    private final ManagedChannel channel;
    private final ClockSyncServiceGrpc.ClockSyncServiceBlockingStub stub;
    private final String host;
    private final int port;

    /**
     * Creates a new client connected (lazily) to the given host and port using plaintext transport.
     *
     * @param host the hostname or IP address of the remote peer; must not be {@code null}
     * @param port the TCP port of the remote peer's gRPC server; must be in [1, 65535]
     */
    public GrpcClockSyncClient(String host, int port) {
        this.host = host;
        this.port = port;
        this.channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        this.stub = ClockSyncServiceGrpc.newBlockingStub(channel);
    }

    /**
     * Sends the local HLC timestamp to the remote peer and returns the peer's merged timestamp.
     *
     * @param localTimestamp the current local HLC timestamp; must not be {@code null}
     * @param localNodeId    the ID of this (calling) node; must not be {@code null}
     * @return the updated timestamp as computed by the remote peer after merging
     */
    public HLCTimestamp syncClock(HLCTimestamp localTimestamp, NodeId localNodeId) {
        var request = ClockSyncRequest.newBuilder()
                .setTimestamp(ProtoMapper.toProto(localTimestamp))
                .setSourceNodeId(localNodeId.getValue())
                .build();
        var response = stub.syncClock(request);
        return ProtoMapper.toDomain(response.getUpdatedTimestamp());
    }

    /**
     * Retrieves the current cluster time as reported by the remote peer.
     *
     * @return the peer's current HLC timestamp
     */
    public HLCTimestamp getClusterTime() {
        var response = stub.getClusterTime(Empty.getDefaultInstance());
        return ProtoMapper.toDomain(response);
    }

    /**
     * Returns the host this client is connected to.
     *
     * @return the remote host
     */
    public String getHost() {
        return host;
    }

    /**
     * Returns the port this client is connected to.
     *
     * @return the remote port
     */
    public int getPort() {
        return port;
    }

    /**
     * Shuts down the underlying channel, waiting up to 5 seconds for pending RPCs to finish.
     *
     * @throws Exception if the shutdown is interrupted
     */
    @Override
    public void close() throws Exception {
        channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
    }
}
