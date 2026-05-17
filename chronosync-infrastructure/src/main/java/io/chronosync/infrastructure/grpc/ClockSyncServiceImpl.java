package io.chronosync.infrastructure.grpc;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.service.ClockService;
import io.chronosync.infrastructure.grpc.proto.ClockSyncRequest;
import io.chronosync.infrastructure.grpc.proto.ClockSyncResponse;
import io.chronosync.infrastructure.grpc.proto.ClockSyncServiceGrpc;
import io.chronosync.infrastructure.grpc.proto.Empty;
import io.chronosync.infrastructure.grpc.proto.HLCTimestampProto;
import io.chronosync.infrastructure.grpc.proto.HeartbeatRequest;
import io.chronosync.infrastructure.grpc.proto.HeartbeatResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

/**
 * gRPC service implementation for {@code ClockSyncService} as defined in {@code chronosync.proto}.
 *
 * <p>Delegates all clock state management to the injected {@link ClockService}. Each RPC method
 * converts between protobuf wire types and domain types via {@link ProtoMapper}, then forwards to
 * the domain service. Errors are surfaced as gRPC {@link Status#INTERNAL} failures so that clients
 * receive structured error responses rather than silently dropped connections.
 */
final class ClockSyncServiceImpl extends ClockSyncServiceGrpc.ClockSyncServiceImplBase {

    private final ClockService clockService;

    /**
     * Creates a new {@code ClockSyncServiceImpl} backed by the given {@link ClockService}.
     *
     * @param clockService the domain clock service; must not be {@code null}
     */
    ClockSyncServiceImpl(ClockService clockService) {
        this.clockService = clockService;
    }

    /**
     * Accepts a remote node's current timestamp, merges it into the local HLC via
     * {@link ClockService#update(HLCTimestamp)}, and returns the resulting updated timestamp.
     *
     * @param request          the incoming sync request containing the remote timestamp
     * @param responseObserver the gRPC response observer
     */
    @Override
    public void syncClock(ClockSyncRequest request, StreamObserver<ClockSyncResponse> responseObserver) {
        try {
            HLCTimestamp remoteTs = ProtoMapper.toDomain(request.getTimestamp());
            HLCTimestamp updatedTs = clockService.update(remoteTs);

            ClockSyncResponse response = ClockSyncResponse.newBuilder()
                    .setUpdatedTimestamp(ProtoMapper.toProto(updatedTs))
                    .setSuccess(true)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    /**
     * Returns the current cluster time as seen by this node by calling {@link ClockService#now()}.
     *
     * @param request          an empty request message
     * @param responseObserver the gRPC response observer
     */
    @Override
    public void getClusterTime(Empty request, StreamObserver<HLCTimestampProto> responseObserver) {
        try {
            HLCTimestamp currentTs = clockService.now();

            responseObserver.onNext(ProtoMapper.toProto(currentTs));
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    /**
     * Handles a heartbeat from a peer node. Updates the local clock with the sender's timestamp
     * and responds with {@code alive=true} and the resulting server time.
     *
     * @param request          the heartbeat request containing the sender node ID and timestamp
     * @param responseObserver the gRPC response observer
     */
    @Override
    public void heartbeat(HeartbeatRequest request, StreamObserver<HeartbeatResponse> responseObserver) {
        try {
            HLCTimestamp remoteTs = ProtoMapper.toDomain(request.getCurrentTime());
            HLCTimestamp updatedTs = clockService.update(remoteTs);

            HeartbeatResponse response = HeartbeatResponse.newBuilder()
                    .setAlive(true)
                    .setServerTime(ProtoMapper.toProto(updatedTs))
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
