package io.chronosync.domain.repository;

import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.HLCTimestamp;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Event persistence.
 *
 * <p>This is a Port in Hexagonal Architecture - the interface is defined
 * in the domain layer, but implementations are in the infrastructure layer.
 *
 * <p><b>Design Pattern:</b> Repository Pattern, Dependency Inversion
 * <p><b>SOLID:</b> Dependency Inversion, Interface Segregation
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface EventRepository {

  /**
   * Saves an event to the repository.
   *
   * @param event event to save
   * @return saved event (may include generated fields)
   */
  Event save(Event event);

  /**
   * Finds an event by its ID.
   *
   * @param id event ID
   * @return optional containing the event if found
   */
  Optional<Event> findById(EventId id);

  /**
   * Finds all events ordered by HLC timestamp.
   *
   * @return list of events in causal order
   */
  List<Event> findAllOrderedByTimestamp();

  /**
   * Finds events within a timestamp range.
   *
   * @param start start timestamp (inclusive)
   * @param end end timestamp (inclusive)
   * @return list of events in the range
   */
  List<Event> findByTimestampRange(HLCTimestamp start, HLCTimestamp end);

  /**
   * Finds events after a specific timestamp.
   *
   * @param timestamp timestamp threshold
   * @param limit maximum number of events to return
   * @return list of events after the timestamp
   */
  List<Event> findEventsAfter(HLCTimestamp timestamp, int limit);

  /**
   * Counts total number of events.
   *
   * @return event count
   */
  long count();

  /**
   * Deletes all events before a specific timestamp.
   *
   * <p>Useful for garbage collection of old events.
   *
   * @param timestamp threshold timestamp
   * @return number of events deleted
   */
  long deleteEventsBefore(HLCTimestamp timestamp);

  /**
   * Checks if an event exists.
   *
   * @param id event ID
   * @return true if event exists
   */
  boolean exists(EventId id);
}
