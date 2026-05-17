package io.chronosync.autoconfigure;

import io.chronosync.application.port.DomainEventPublisher;
import io.chronosync.application.usecase.GenerateTimestampUseCase;
import io.chronosync.application.usecase.QueryEventsUseCase;
import io.chronosync.application.usecase.RecordEventUseCase;
import io.chronosync.application.usecase.SyncClockUseCase;
import io.chronosync.domain.event.DomainEvent;
import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.repository.ClockStateRepository;
import io.chronosync.domain.repository.EventRepository;
import io.chronosync.domain.service.ClockService;
import io.chronosync.infrastructure.clock.HybridLogicalClock;
import io.chronosync.infrastructure.grpc.GrpcClockSyncServer;
import io.chronosync.infrastructure.persistence.rocksdb.EventSerializer;
import io.chronosync.infrastructure.persistence.rocksdb.RocksDBClockStateRepository;
import io.chronosync.infrastructure.persistence.rocksdb.RocksDBConfig;
import io.chronosync.infrastructure.persistence.rocksdb.RocksDBEventRepository;
import io.chronosync.presentation.rest.ClockController;
import io.chronosync.presentation.rest.EventController;
import org.rocksdb.RocksDBException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Spring Boot auto-configuration for the ChronoSync framework.
 *
 * <p>This class wires the full ChronoSync object graph — from low-level
 * infrastructure beans (RocksDB, HLC) through application-layer use cases
 * up to the REST controllers — using
 * {@link ConditionalOnMissingBean} guards throughout so that any bean can
 * be replaced by an application-declared alternative.</p>
 *
 * <p>The configuration is activated automatically by Spring Boot's
 * auto-configuration mechanism via the entry in
 * {@code META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports}.
 * No additional annotation is required on the application class.</p>
 *
 * <p>All ChronoSync properties are sourced from the {@code chronosync.*}
 * namespace; see {@link ChronoSyncProperties} for the full list and their
 * defaults.</p>
 *
 * @see ChronoSyncProperties
 */
@Configuration
@EnableConfigurationProperties(ChronoSyncProperties.class)
public class ChronoSyncAutoConfiguration {

    // -------------------------------------------------------------------------
    // Domain identity
    // -------------------------------------------------------------------------

    /**
     * Creates the {@link NodeId} that uniquely identifies this node within
     * the distributed cluster.
     *
     * <p>When {@code chronosync.node-id} is set in the application
     * configuration, that value (a UUID v4 string) is used directly.
     * Otherwise a random UUID is generated at startup.</p>
     *
     * @param props bound configuration properties
     * @return the node identifier for this application instance
     */
    @Bean
    @ConditionalOnMissingBean
    public NodeId chronoSyncNodeId(ChronoSyncProperties props) {
        return props.getNodeId() != null
                ? NodeId.of(props.getNodeId())
                : NodeId.generate();
    }

    // -------------------------------------------------------------------------
    // Clock service
    // -------------------------------------------------------------------------

    /**
     * Creates the {@link ClockService} backed by a {@link HybridLogicalClock}.
     *
     * <p>Applications can override this bean to supply a custom clock
     * implementation (e.g. a mock for tests).</p>
     *
     * @param nodeId the node identifier produced by {@link #chronoSyncNodeId}
     * @return the primary clock service for this node
     */
    @Bean
    @ConditionalOnMissingBean
    public ClockService clockService(NodeId nodeId) {
        return new HybridLogicalClock(nodeId);
    }

    // -------------------------------------------------------------------------
    // RocksDB infrastructure
    // -------------------------------------------------------------------------

    /**
     * Creates the {@link RocksDBConfig} that controls where and how RocksDB
     * stores its data on this node.
     *
     * @param props bound configuration properties
     * @return a default RocksDB configuration pointing at
     *         {@code chronosync.data-directory}
     */
    @Bean
    @ConditionalOnMissingBean
    public RocksDBConfig rocksDBConfig(ChronoSyncProperties props) {
        return RocksDBConfig.defaultConfig(props.getDataDirectory());
    }

    /**
     * Opens (or creates) the RocksDB database instance used by all
     * ChronoSync repositories.
     *
     * <p>The native RocksDB library is loaded automatically before the
     * database is opened. Spring calls the {@code close()} method on this
     * bean when the application context shuts down, releasing native
     * resources.</p>
     *
     * @param config the RocksDB configuration produced by
     *               {@link #rocksDBConfig}
     * @return an open {@link org.rocksdb.RocksDB} instance
     * @throws RocksDBException if the database cannot be opened
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean
    public org.rocksdb.RocksDB rocksDB(RocksDBConfig config) throws RocksDBException {
        org.rocksdb.RocksDB.loadLibrary();
        return org.rocksdb.RocksDB.open(config.buildOptions(), config.getDataDirectory());
    }

    /**
     * Creates the {@link EventSerializer} used to serialise and deserialise
     * {@code Event} aggregates to and from RocksDB byte arrays.
     *
     * @return a default event serialiser
     */
    @Bean
    @ConditionalOnMissingBean
    public EventSerializer eventSerializer() {
        return new EventSerializer();
    }

    /**
     * Creates the {@link EventRepository} backed by RocksDB.
     *
     * @param db         the open RocksDB instance
     * @param serializer the event serialiser
     * @return a RocksDB-backed event repository
     */
    @Bean
    @ConditionalOnMissingBean
    public EventRepository eventRepository(org.rocksdb.RocksDB db,
                                           EventSerializer serializer) {
        return new RocksDBEventRepository(db, serializer);
    }

    /**
     * Creates the {@link ClockStateRepository} backed by RocksDB.
     *
     * <p>The clock-state repository persists the latest HLC state so that
     * the clock survives node restarts without regressing.</p>
     *
     * @param db the open RocksDB instance
     * @return a RocksDB-backed clock-state repository
     */
    @Bean
    @ConditionalOnMissingBean
    public ClockStateRepository clockStateRepository(org.rocksdb.RocksDB db) {
        return new RocksDBClockStateRepository(db);
    }

    // -------------------------------------------------------------------------
    // Application ports
    // -------------------------------------------------------------------------

    /**
     * Creates a no-op {@link DomainEventPublisher} that silently discards
     * all domain events.
     *
     * <p>Applications that wish to route domain events to a message broker
     * or an in-process bus should declare their own
     * {@link DomainEventPublisher} bean; this default will then be skipped
     * due to the {@link ConditionalOnMissingBean} guard.</p>
     *
     * @return a no-op domain event publisher
     */
    @Bean
    @ConditionalOnMissingBean
    public DomainEventPublisher domainEventPublisher() {
        return new DomainEventPublisher() {
            @Override
            public void publish(DomainEvent event) {
                // No-op: replace by declaring your own DomainEventPublisher bean.
            }

            @Override
            public void publishAll(List<DomainEvent> events) {
                // No-op: replace by declaring your own DomainEventPublisher bean.
            }
        };
    }

    // -------------------------------------------------------------------------
    // Use cases
    // -------------------------------------------------------------------------

    /**
     * Creates the {@link GenerateTimestampUseCase} that reads the current
     * HLC timestamp from the local clock.
     *
     * @param clock the clock service
     * @return the generate-timestamp use case
     */
    @Bean
    @ConditionalOnMissingBean
    public GenerateTimestampUseCase generateTimestampUseCase(ClockService clock) {
        return new GenerateTimestampUseCase(clock);
    }

    /**
     * Creates the {@link RecordEventUseCase} that persists a new domain
     * event and assigns it an HLC timestamp.
     *
     * @param clock     the clock service
     * @param repo      the event repository
     * @param publisher the domain event publisher
     * @return the record-event use case
     */
    @Bean
    @ConditionalOnMissingBean
    public RecordEventUseCase recordEventUseCase(ClockService clock,
                                                 EventRepository repo,
                                                 DomainEventPublisher publisher) {
        return new RecordEventUseCase(clock, repo, publisher);
    }

    /**
     * Creates the {@link SyncClockUseCase} that advances the local HLC by
     * merging it with a remote timestamp.
     *
     * @param clock     the clock service
     * @param publisher the domain event publisher
     * @return the sync-clock use case
     */
    @Bean
    @ConditionalOnMissingBean
    public SyncClockUseCase syncClockUseCase(ClockService clock,
                                             DomainEventPublisher publisher) {
        return new SyncClockUseCase(clock, publisher);
    }

    /**
     * Creates the {@link QueryEventsUseCase} that retrieves previously
     * recorded events from the repository.
     *
     * @param repo the event repository
     * @return the query-events use case
     */
    @Bean
    @ConditionalOnMissingBean
    public QueryEventsUseCase queryEventsUseCase(EventRepository repo) {
        return new QueryEventsUseCase(repo);
    }

    // -------------------------------------------------------------------------
    // REST controllers
    // -------------------------------------------------------------------------

    /**
     * Registers the {@link ClockController} as a Spring-managed bean.
     *
     * <p>Because {@link ClockController} carries {@code @RestController}
     * directly, Spring MVC automatically discovers and registers its request
     * mappings once the bean is present in the context.</p>
     *
     * @param gen  the generate-timestamp use case
     * @param sync the sync-clock use case
     * @return the clock REST controller
     */
    @Bean
    @ConditionalOnMissingBean
    public ClockController clockController(GenerateTimestampUseCase gen,
                                           SyncClockUseCase sync) {
        return new ClockController(gen, sync);
    }

    /**
     * Registers the {@link EventController} as a Spring-managed bean.
     *
     * <p>Because {@link EventController} carries {@code @RestController}
     * directly, Spring MVC automatically discovers and registers its request
     * mappings once the bean is present in the context.</p>
     *
     * @param record the record-event use case
     * @param query  the query-events use case
     * @return the event REST controller
     */
    @Bean
    @ConditionalOnMissingBean
    public EventController eventController(RecordEventUseCase record,
                                           QueryEventsUseCase query) {
        return new EventController(record, query);
    }

    // -------------------------------------------------------------------------
    // Optional infrastructure services
    // -------------------------------------------------------------------------

    /**
     * Creates and registers the embedded gRPC clock-sync server.
     *
     * <p>This bean is only created when
     * {@code chronosync.enable-grpc-server=true} (the default). Disable it
     * by setting {@code chronosync.enable-grpc-server=false} in application
     * configuration.</p>
     *
     * <p>The server is started by the infrastructure layer's own lifecycle
     * hooks; callers may also start and stop it manually via
     * {@link GrpcClockSyncServer#start()} and
     * {@link GrpcClockSyncServer#stop()}.</p>
     *
     * @param clockService the local HLC clock service
     * @param props        bound configuration properties (used for the gRPC port)
     * @return a configured (but not yet started) gRPC clock-sync server
     */
    @Bean
    @ConditionalOnProperty(
            name = "chronosync.enable-grpc-server",
            havingValue = "true",
            matchIfMissing = true)
    @ConditionalOnMissingBean
    public GrpcClockSyncServer grpcClockSyncServer(ClockService clockService,
                                                   ChronoSyncProperties props) {
        return new GrpcClockSyncServer(clockService, props.getGrpcPort());
    }
}
