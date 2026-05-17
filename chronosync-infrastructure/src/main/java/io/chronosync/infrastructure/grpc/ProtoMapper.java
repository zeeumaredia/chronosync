package io.chronosync.infrastructure.grpc;

// Note: imports below reference classes generated from chronosync.proto at compile time.
// Run `mvn generate-sources` (or equivalent) to produce these classes before compiling this module.
// import io.chronosync.infrastructure.grpc.proto.HLCTimestampProto;

import io.chronosync.domain.model.HLCTimestamp;

/**
 * Converts between domain model types and protobuf-generated types.
 *
 * <p>This class depends on code generated from {@code chronosync.proto} via the protobuf compiler.
 * Generated classes live in the {@code io.chronosync.infrastructure.grpc.proto} package and are
 * produced during the Maven {@code generate-sources} phase by the {@code protobuf-maven-plugin}.
 */
final class ProtoMapper {

    private ProtoMapper() {}

    /**
     * Converts a protobuf {@link io.chronosync.infrastructure.grpc.proto.HLCTimestampProto} to a
     * domain {@link HLCTimestamp}.
     *
     * @param proto the protobuf timestamp message; must not be {@code null}
     * @return the equivalent domain timestamp
     */
    static HLCTimestamp toDomain(io.chronosync.infrastructure.grpc.proto.HLCTimestampProto proto) {
        return new HLCTimestamp(proto.getPhysical(), proto.getLogical(), proto.getNodeId());
    }

    /**
     * Converts a domain {@link HLCTimestamp} to a protobuf
     * {@link io.chronosync.infrastructure.grpc.proto.HLCTimestampProto}.
     *
     * @param ts the domain timestamp; must not be {@code null}
     * @return the equivalent protobuf message
     */
    static io.chronosync.infrastructure.grpc.proto.HLCTimestampProto toProto(HLCTimestamp ts) {
        return io.chronosync.infrastructure.grpc.proto.HLCTimestampProto.newBuilder()
                .setPhysical(ts.getPhysical())
                .setLogical(ts.getLogical())
                .setNodeId(ts.getNodeId())
                .build();
    }
}
