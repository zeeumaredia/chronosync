package io.chronosync.infrastructure.persistence.rocksdb;

import io.chronosync.domain.exception.ChronoSyncException;
import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.repository.EventRepository;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.rocksdb.RocksDB;
import org.rocksdb.RocksDBException;
import org.rocksdb.RocksIterator;
import org.rocksdb.WriteBatch;
import org.rocksdb.WriteOptions;

/**
 * RocksDB-backed implementation of {@link EventRepository}.
 *
 * <p>Persistence model:
 * <ul>
 *   <li><b>Key</b>: UTF-8 bytes of {@code event.getId().getValue()}</li>
 *   <li><b>Value</b>: serialized bytes produced by {@link EventSerializer}</li>
 * </ul>
 *
 * <p>RocksDB does not natively support ordered iteration by HLC timestamp,
 * so range/ordering queries load all events into memory and sort/filter in-process.
 * For large data sets consider a column-family keyed by timestamp.
 *
 * <p>This class is thread-safe provided the underlying {@link RocksDB} instance is
 * not closed while operations are in flight.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class RocksDBEventRepository implements EventRepository {

  private final RocksDB db;
  private final EventSerializer serializer;

  /**
   * Creates a new {@code RocksDBEventRepository}.
   *
   * @param db         open {@link RocksDB} instance; must not be {@code null}
   * @param serializer {@link EventSerializer} used for encoding/decoding; must not be {@code null}
   */
  public RocksDBEventRepository(RocksDB db, EventSerializer serializer) {
    this.db         = Objects.requireNonNull(db, "RocksDB instance must not be null");
    this.serializer = Objects.requireNonNull(serializer, "EventSerializer must not be null");
  }

  /**
   * Persists an event to RocksDB.
   *
   * @param event the event to persist; must not be {@code null}
   * @return the same event instance (idempotent)
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the underlying RocksDB write fails
   */
  @Override
  public Event save(Event event) {
    Objects.requireNonNull(event, "Event must not be null");

    byte[] key   = eventIdToKey(event.getId());
    byte[] value = serializer.serialize(event);

    try {
      db.put(key, value);
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to save event " + event.getId().getValue(),
          e);
    }
    return event;
  }

  /**
   * Retrieves an event by its identifier.
   *
   * @param id event identifier; must not be {@code null}
   * @return {@link Optional} containing the event if present, empty otherwise
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the RocksDB read fails
   */
  @Override
  public Optional<Event> findById(EventId id) {
    Objects.requireNonNull(id, "EventId must not be null");

    byte[] key = eventIdToKey(id);
    byte[] value;
    try {
      value = db.get(key);
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to read event " + id.getValue(),
          e);
    }

    if (value == null) {
      return Optional.empty();
    }
    return Optional.of(serializer.deserialize(key, value));
  }

  /**
   * Returns all stored events sorted in HLC timestamp order.
   *
   * <p>The sort is performed in-process after a full scan of the store.
   *
   * @return list of all events in causal order; never {@code null}
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if iteration fails
   */
  @Override
  public List<Event> findAllOrderedByTimestamp() {
    List<Event> events = scanAll();
    events.sort(Comparator.comparing(Event::getTimestamp));
    return events;
  }

  /**
   * Returns all events whose HLC timestamps fall within {@code [start, end]} (inclusive).
   *
   * @param start start of the range (inclusive); must not be {@code null}
   * @param end   end of the range (inclusive); must not be {@code null}
   * @return filtered, timestamp-ordered list; never {@code null}
   */
  @Override
  public List<Event> findByTimestampRange(HLCTimestamp start, HLCTimestamp end) {
    Objects.requireNonNull(start, "Start timestamp must not be null");
    Objects.requireNonNull(end, "End timestamp must not be null");

    List<Event> result = new ArrayList<>();
    for (Event event : findAllOrderedByTimestamp()) {
      HLCTimestamp ts = event.getTimestamp();
      if (!ts.happenedBefore(start) && !ts.happenedAfter(end)) {
        result.add(event);
      }
    }
    return result;
  }

  /**
   * Returns up to {@code limit} events whose timestamps are strictly after {@code timestamp},
   * in causal order.
   *
   * @param timestamp exclusive lower bound; must not be {@code null}
   * @param limit     maximum number of results to return; must be positive
   * @return filtered list; never {@code null}
   * @throws IllegalArgumentException if {@code limit} is not positive
   */
  @Override
  public List<Event> findEventsAfter(HLCTimestamp timestamp, int limit) {
    Objects.requireNonNull(timestamp, "Timestamp must not be null");
    if (limit <= 0) {
      throw new IllegalArgumentException("Limit must be positive, got " + limit);
    }

    List<Event> result = new ArrayList<>();
    for (Event event : findAllOrderedByTimestamp()) {
      if (event.getTimestamp().happenedAfter(timestamp)) {
        result.add(event);
        if (result.size() >= limit) {
          break;
        }
      }
    }
    return result;
  }

  /**
   * Counts the total number of events stored in RocksDB.
   *
   * @return event count
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if iteration fails
   */
  @Override
  public long count() {
    long count = 0L;
    RocksIterator iterator = db.newIterator();
    try {
      for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
        count++;
      }
    } finally {
      iterator.close();
    }
    return count;
  }

  /**
   * Deletes all events whose timestamps are strictly before {@code timestamp}.
   *
   * <p>Deletions are issued as a single {@link WriteBatch} for atomicity.
   *
   * @param timestamp exclusive upper bound; must not be {@code null}
   * @return number of events deleted
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the batch write fails
   */
  @Override
  public long deleteEventsBefore(HLCTimestamp timestamp) {
    Objects.requireNonNull(timestamp, "Timestamp must not be null");

    List<byte[]> keysToDelete = new ArrayList<>();
    RocksIterator iterator = db.newIterator();
    try {
      for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
        byte[] key   = iterator.key();
        byte[] value = iterator.value();
        Event event  = serializer.deserialize(key, value);
        if (event.getTimestamp().happenedBefore(timestamp)) {
          keysToDelete.add(key);
        }
      }
    } finally {
      iterator.close();
    }

    if (keysToDelete.isEmpty()) {
      return 0L;
    }

    try (WriteBatch batch = new WriteBatch();
         WriteOptions writeOptions = new WriteOptions()) {
      for (byte[] key : keysToDelete) {
        batch.delete(key);
      }
      db.write(writeOptions, batch);
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to delete events before " + timestamp,
          e);
    }

    return keysToDelete.size();
  }

  /**
   * Checks whether an event with the given identifier is stored.
   *
   * @param id event identifier; must not be {@code null}
   * @return {@code true} if the event exists
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the RocksDB read fails
   */
  @Override
  public boolean exists(EventId id) {
    Objects.requireNonNull(id, "EventId must not be null");
    try {
      return db.get(eventIdToKey(id)) != null;
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to check existence of event " + id.getValue(),
          e);
    }
  }

  // -------------------------------------------------------------------------
  // Private helpers
  // -------------------------------------------------------------------------

  /**
   * Converts an {@link EventId} to its UTF-8 key bytes.
   *
   * @param id event identifier
   * @return UTF-8 encoded bytes
   */
  private static byte[] eventIdToKey(EventId id) {
    return id.getValue().getBytes(StandardCharsets.UTF_8);
  }

  /**
   * Performs a full scan of the RocksDB store, deserializing every entry.
   *
   * @return mutable list of all stored events (unsorted)
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if deserialization of any entry fails
   */
  private List<Event> scanAll() {
    List<Event> events = new ArrayList<>();
    RocksIterator iterator = db.newIterator();
    try {
      for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
        byte[] key   = iterator.key();
        byte[] value = iterator.value();
        events.add(serializer.deserialize(key, value));
      }
    } finally {
      iterator.close();
    }
    return events;
  }
}
