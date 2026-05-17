package io.chronosync.infrastructure.grpc;

import io.chronosync.domain.service.ClockService;
import io.grpc.Server;
import io.grpc.ServerBuilder;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Manages the lifecycle of the gRPC server that exposes {@code ClockSyncService}.
 *
 * <p>Wraps a {@link Server} built on the given port and registers a single
 * {@link ClockSyncServiceImpl} service handler. Callers should invoke {@link #start()} to bind the
 * port, and either {@link #stop()} for a graceful shutdown or {@link #blockUntilShutdown()} to
 * keep the calling thread alive until the server terminates.
 *
 * <p>Example usage:
 * <pre>{@code
 * GrpcClockSyncServer server = new GrpcClockSyncServer(clockService, 9090);
 * server.start();
 * Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
 * server.blockUntilShutdown();
 * }</pre>
 */
public final class GrpcClockSyncServer {

    private final Server server;
    private final int port;

    /**
     * Creates a new server that will listen on {@code port} and delegate clock-sync RPCs to
     * {@code clockService}.
     *
     * @param clockService the domain clock service; must not be {@code null}
     * @param port         the TCP port to bind; must be in the range [1, 65535]
     */
    public GrpcClockSyncServer(ClockService clockService, int port) {
        this.port = port;
        this.server = ServerBuilder.forPort(port)
                .addService(new ClockSyncServiceImpl(clockService))
                .build();
    }

    /**
     * Starts the gRPC server and begins accepting connections.
     *
     * @throws IOException if the server cannot bind to the configured port
     */
    public void start() throws IOException {
        server.start();
    }

    /**
     * Initiates a graceful shutdown, waiting up to 5 seconds for in-flight RPCs to complete.
     *
     * @throws InterruptedException if the calling thread is interrupted while waiting
     */
    public void stop() throws InterruptedException {
        server.shutdown().awaitTermination(5, TimeUnit.SECONDS);
    }

    /**
     * Blocks the calling thread until the server has terminated. Useful as a keep-alive call in a
     * main thread after {@link #start()}.
     *
     * @throws InterruptedException if the calling thread is interrupted while waiting
     */
    public void blockUntilShutdown() throws InterruptedException {
        server.awaitTermination();
    }

    /**
     * Returns the port this server is configured to listen on.
     *
     * @return the configured TCP port
     */
    public int getPort() {
        return port;
    }

    /**
     * Returns {@code true} if the server has not yet terminated (i.e., it is starting, running, or
     * shutting down but not fully terminated).
     *
     * @return {@code true} while the server is alive
     */
    public boolean isRunning() {
        return !server.isTerminated();
    }
}
