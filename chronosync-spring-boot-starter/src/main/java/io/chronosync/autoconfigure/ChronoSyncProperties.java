package io.chronosync.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalisable configuration properties for the ChronoSync framework.
 *
 * <p>All properties are bound from the {@code chronosync.*} namespace in
 * the application's {@code application.properties} or
 * {@code application.yml} file. Every property ships with a safe default
 * so that a minimal Spring Boot application requires zero configuration to
 * start.</p>
 *
 * <p>Example {@code application.yml} snippet:
 * <pre>{@code
 * chronosync:
 *   node-id: 550e8400-e29b-41d4-a716-446655440000
 *   grpc-port: 9090
 *   data-directory: /var/lib/chronosync
 *   enable-grpc-server: true
 *   enable-gossip: false
 *   max-clock-drift-millis: 60000
 * }</pre>
 *
 * @see ChronoSyncAutoConfiguration
 */
@ConfigurationProperties(prefix = "chronosync")
public class ChronoSyncProperties {

    /**
     * Explicit node identifier (UUID v4).
     * When {@code null} (the default), a random UUID is generated at startup.
     */
    private String nodeId = null;

    /**
     * TCP port on which the embedded gRPC clock-sync server listens.
     * Defaults to {@code 9090}.
     */
    private int grpcPort = 9090;

    /**
     * File-system path to the directory where RocksDB persists event and
     * clock-state data. Defaults to {@code ./chronosync-data} relative to
     * the working directory at application start.
     */
    private String dataDirectory = "./chronosync-data";

    /**
     * Whether to start the embedded gRPC clock-sync server at application
     * startup. Defaults to {@code true}.
     *
     * <p>Set to {@code false} when the application acts purely as a client
     * or when gRPC is managed externally.</p>
     */
    private boolean enableGrpcServer = true;

    /**
     * Whether to activate the SWIM-based gossip membership protocol.
     * Defaults to {@code false} until cluster peer addresses are configured.
     *
     * <p>Enable only when running in a multi-node deployment where at least
     * one seed peer address is reachable.</p>
     */
    private boolean enableGossip = false;

    /**
     * Maximum permissible wall-clock drift (in milliseconds) between this
     * node and a remote peer before the sync operation is rejected.
     * Defaults to {@code 60 000} ms (one minute).
     */
    private long maxClockDriftMillis = 60_000L;

    // -------------------------------------------------------------------------
    // Getters and setters — Spring requires public setters for binding
    // -------------------------------------------------------------------------

    /**
     * Returns the explicit node identifier, or {@code null} if auto-generation
     * is requested.
     *
     * @return UUID v4 string, or {@code null}
     */
    public String getNodeId() {
        return nodeId;
    }

    /**
     * Sets the explicit node identifier.
     *
     * @param nodeId a valid UUID v4 string, or {@code null} to auto-generate
     */
    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    /**
     * Returns the gRPC server port.
     *
     * @return TCP port number (1–65535)
     */
    public int getGrpcPort() {
        return grpcPort;
    }

    /**
     * Sets the gRPC server port.
     *
     * @param grpcPort TCP port number (1–65535)
     */
    public void setGrpcPort(int grpcPort) {
        this.grpcPort = grpcPort;
    }

    /**
     * Returns the RocksDB data directory path.
     *
     * @return file-system path string
     */
    public String getDataDirectory() {
        return dataDirectory;
    }

    /**
     * Sets the RocksDB data directory path.
     *
     * @param dataDirectory file-system path to the data directory
     */
    public void setDataDirectory(String dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    /**
     * Returns whether the embedded gRPC server is enabled.
     *
     * @return {@code true} if the server should start
     */
    public boolean isEnableGrpcServer() {
        return enableGrpcServer;
    }

    /**
     * Sets whether the embedded gRPC server should start.
     *
     * @param enableGrpcServer {@code true} to enable, {@code false} to disable
     */
    public void setEnableGrpcServer(boolean enableGrpcServer) {
        this.enableGrpcServer = enableGrpcServer;
    }

    /**
     * Returns whether the gossip membership protocol is enabled.
     *
     * @return {@code true} if gossip is active
     */
    public boolean isEnableGossip() {
        return enableGossip;
    }

    /**
     * Sets whether the SWIM gossip membership protocol should start.
     *
     * @param enableGossip {@code true} to enable, {@code false} to disable
     */
    public void setEnableGossip(boolean enableGossip) {
        this.enableGossip = enableGossip;
    }

    /**
     * Returns the maximum permitted clock drift in milliseconds.
     *
     * @return drift threshold in milliseconds
     */
    public long getMaxClockDriftMillis() {
        return maxClockDriftMillis;
    }

    /**
     * Sets the maximum permitted clock drift in milliseconds.
     *
     * @param maxClockDriftMillis positive number of milliseconds
     */
    public void setMaxClockDriftMillis(long maxClockDriftMillis) {
        this.maxClockDriftMillis = maxClockDriftMillis;
    }

    @Override
    public String toString() {
        return "ChronoSyncProperties{"
                + "nodeId='" + nodeId + '\''
                + ", grpcPort=" + grpcPort
                + ", dataDirectory='" + dataDirectory + '\''
                + ", enableGrpcServer=" + enableGrpcServer
                + ", enableGossip=" + enableGossip
                + ", maxClockDriftMillis=" + maxClockDriftMillis
                + '}';
    }
}
