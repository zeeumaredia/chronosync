package io.chronosync.application.usecase;

import io.chronosync.application.dto.EventDto;
import io.chronosync.application.dto.HLCTimestampDto;
import io.chronosync.application.dto.QueryEventsCommand;
import io.chronosync.domain.exception.ChronoSyncException;
import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.repository.EventRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Use case for querying recorded events.
 *
 * <p>Supports three query modes driven by the optional timestamp bounds in
 * {@link QueryEventsCommand}:
 * <ul>
 *   <li>Both {@code from} and {@code to} present – timestamp range query.</li>
 *   <li>Only {@code from} present – events after a given timestamp up to {@code limit}.</li>
 *   <li>Neither present – all events ordered by HLC timestamp, limited to {@code limit}.</li>
 * </ul>
 *
 * <p>Also exposes a convenience method {@link #findById(String)} for looking up a
 * single event by its string identifier.
 *
 * <p><b>Collaborators:</b> {@link EventRepository}
 * <p><b>Design Pattern:</b> Use Case (Clean Architecture), Query Object
 * <p><b>SOLID:</b> Single Responsibility, Dependency Inversion
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class QueryEventsUseCase {

  private final EventRepository repository;

  /**
   * Creates a new {@code QueryEventsUseCase}.
   *
   * @param repository the event persistence port; must not be {@code null}
   */
  public QueryEventsUseCase(EventRepository repository) {
    this.repository = Objects.requireNonNull(repository, "repository must not be null");
  }

  /**
   * Executes the query-events use case.
   *
   * @param command the query parameters; must not be {@code null}
   * @return ordered list of matching events as DTOs
   */
  public List<EventDto> execute(QueryEventsCommand command) {
    Objects.requireNonNull(command, "command must not be null");

    Optional<HLCTimestampDto> from = command.getFromTimestamp();
    Optional<HLCTimestampDto> to = command.getToTimestamp();

    List<Event> events;

    if (from.isPresent() && to.isPresent()) {
      // Range query
      events = repository.findByTimestampRange(
          from.get().toDomain(), to.get().toDomain());
    } else if (from.isPresent()) {
      // Events after a given timestamp
      events = repository.findEventsAfter(from.get().toDomain(), command.getLimit());
    } else {
      // All events; apply limit in the application layer
      List<Event> all = repository.findAllOrderedByTimestamp();
      events = all.size() <= command.getLimit()
          ? all
          : all.subList(0, command.getLimit());
    }

    return events.stream()
        .map(EventDto::from)
        .collect(Collectors.toList());
  }

  /**
   * Finds a single event by its string identifier.
   *
   * @param id the event ID string; must not be {@code null}
   * @return DTO for the found event
   * @throws ChronoSyncException with {@code EVENT_NOT_FOUND} if no event exists with the given ID
   */
  public EventDto findById(String id) {
    Objects.requireNonNull(id, "id must not be null");

    return repository.findById(EventId.of(id))
        .map(EventDto::from)
        .orElseThrow(() -> new ChronoSyncException(
            ChronoSyncException.ErrorCode.EVENT_NOT_FOUND,
            "Event not found: " + id));
  }
}
