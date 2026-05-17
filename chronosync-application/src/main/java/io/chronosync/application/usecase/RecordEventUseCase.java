package io.chronosync.application.usecase;

import io.chronosync.application.dto.EventDto;
import io.chronosync.application.dto.RecordEventCommand;
import io.chronosync.application.port.DomainEventPublisher;
import io.chronosync.domain.event.EventRecorded;
import io.chronosync.domain.exception.ChronoSyncException;
import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.EventMetadata;
import io.chronosync.domain.model.EventPayload;
import io.chronosync.domain.model.EventType;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.repository.EventRepository;
import io.chronosync.domain.service.ClockService;
import java.util.Objects;

/**
 * Use case for recording a new causally-ordered event.
 *
 * <p>Orchestrates the following steps:
 * <ol>
 *   <li>Validate the incoming command.</li>
 *   <li>Advance the local HLC clock to stamp the event.</li>
 *   <li>Construct an {@link Event} aggregate with the generated timestamp.</li>
 *   <li>Raise an {@link EventRecorded} domain event on the aggregate.</li>
 *   <li>Persist the event via the repository.</li>
 *   <li>Publish all accumulated domain events.</li>
 *   <li>Return an {@link EventDto} for the caller.</li>
 * </ol>
 *
 * <p><b>Collaborators:</b> {@link ClockService}, {@link EventRepository},
 * {@link DomainEventPublisher}
 * <p><b>Design Pattern:</b> Use Case (Clean Architecture), Transaction Script
 * <p><b>SOLID:</b> Single Responsibility, Dependency Inversion
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class RecordEventUseCase {

  private final ClockService clock;
  private final EventRepository repository;
  private final DomainEventPublisher publisher;

  /**
   * Creates a new {@code RecordEventUseCase}.
   *
   * @param clock      the HLC clock service; must not be {@code null}
   * @param repository the event persistence port; must not be {@code null}
   * @param publisher  the domain-event publishing port; must not be {@code null}
   */
  public RecordEventUseCase(
      ClockService clock, EventRepository repository, DomainEventPublisher publisher) {
    this.clock = Objects.requireNonNull(clock, "clock must not be null");
    this.repository = Objects.requireNonNull(repository, "repository must not be null");
    this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
  }

  /**
   * Executes the record-event use case.
   *
   * @param command the command describing the event to record; must not be {@code null}
   * @return DTO representing the persisted event
   * @throws ChronoSyncException with {@code VALIDATION_ERROR} if the command payload is invalid
   */
  public EventDto execute(RecordEventCommand command) {
    Objects.requireNonNull(command, "command must not be null");
    if (command.getPayload() == null || command.getPayload().isEmpty()) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.VALIDATION_ERROR,
          "RecordEventCommand payload must not be null or empty");
    }

    // Step 1: advance the local HLC clock
    HLCTimestamp ts = clock.now();

    // Step 2: build the event metadata
    EventMetadata metadata = EventMetadata.builder()
        .correlationId(command.getCorrelationId())
        .causationId(command.getCausationId())
        .sourceNode(clock.getNodeId())
        .build();

    // Step 3: construct the event aggregate
    Event event = Event.builder()
        .id(EventId.generate())
        .timestamp(ts)
        .type(EventType.DOMAIN_EVENT)
        .payload(EventPayload.SimplePayload.of(command.getPayload()))
        .metadata(metadata)
        .build();

    // Step 4: raise an EventRecorded domain event on the aggregate
    event.addDomainEvent(
        new EventRecorded(clock.getNodeId(), ts, event.getId(), event.getType()));

    // Step 5: persist
    Event savedEvent = repository.save(event);

    // Step 6: publish accumulated domain events
    publisher.publishAll(savedEvent.pullDomainEvents());

    // Step 7: return DTO
    return EventDto.from(savedEvent);
  }
}
