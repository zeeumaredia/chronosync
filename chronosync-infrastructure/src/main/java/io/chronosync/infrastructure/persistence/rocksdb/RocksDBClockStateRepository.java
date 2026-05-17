package io.chronosync.infrastructure.persistence.rocksdb;

import io.chronosync.domain.exception.ChronoSyncException;
import io.chronosync.domain.model.ClockState;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import io.chronosync.domain.repository.ClockStateRepository;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.rocksdb.RocksDB;
import org.rocksdb.RocksDBException;
import org.rocksdb.RocksIterator;

/**
 * RocksDB-backed implementation of {@link ClockStateRepository}.
 *
 * <p>Persistence model:
 * <ul>
 *   <li><b>Key</b>: UTF-8 bytes of {@link NodeId#getValue()}</li>
 *   <li><b>Value</b>: 28-byte serialized {@link HLCTimestamp} produced by
 *       {@link HLCTimestamp#toBytes()}</li>
 * </ul>
 *
 * <p>Each node's clock state occupies exactly one key-value pair.  A {@code save}
 * unconditionally overwrites any prior entry for the same node.
 *
 * <p>This class is thread-safe provided the underlying {@link RocksDB} instance is
 * not closed while operations are in flight.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class RocksDBClockStateRepository implements ClockStateRepository {

  private final RocksDB db;

  /**
   * Creates a new {@code RocksDBClockStateRepository}.
   *
   * @param db open {@link RocksDB} instance; must not be {@code null}
   */
  public RocksDBClockStateRepository(RocksDB db) {
    this.db = Objects.requireNonNull(db, "RocksDB instance must not be null");
  }

  /**
   * Persists the latest HLC timestamp for the given node.
   *
   * <p>An existing entry for the same node is replaced unconditionally.
   *
   * @param nodeId    node whose clock state is being saved; must not be {@code null}
   * @param timestamp current HLC timestamp to persist; must not be {@code null}
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the RocksDB write fails
   */
  @Override
  public void saveClockState(NodeId nodeId, HLCTimestamp timestamp) {
    Objects.requireNonNull(nodeId, "NodeId must not be null");
    Objects.requireNonNull(timestamp, "HLCTimestamp must not be null");

    byte[] key   = nodeIdToKey(nodeId);
    byte[] value = timestamp.toBytes();

    try {
      db.put(key, value);
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to save clock state for node " + nodeId.getValue(),
          e);
    }
  }

  /**
   * Loads the persisted HLC timestamp for a node.
   *
   * @param nodeId node to look up; must not be {@code null}
   * @return {@link Optional} containing the timestamp if a state is persisted,
   *         empty otherwise
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the RocksDB read fails
   */
  @Override
  public Optional<HLCTimestamp> loadClockState(NodeId nodeId) {
    Objects.requireNonNull(nodeId, "NodeId must not be null");

    byte[] value;
    try {
      value = db.get(nodeIdToKey(nodeId));
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to load clock state for node " + nodeId.getValue(),
          e);
    }

    if (value == null) {
      return Optional.empty();
    }
    return Optional.of(HLCTimestamp.fromBytes(value));
  }

  /**
   * Removes the persisted clock state for the given node.
   *
   * <p>This method is a no-op if the node has no existing clock state.
   *
   * @param nodeId node whose clock state should be removed; must not be {@code null}
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if the RocksDB delete fails
   */
  @Override
  public void deleteClockState(NodeId nodeId) {
    Objects.requireNonNull(nodeId, "NodeId must not be null");

    try {
      db.delete(nodeIdToKey(nodeId));
    } catch (RocksDBException e) {
      throw new ChronoSyncException(
          ChronoSyncException.ErrorCode.PERSISTENCE_ERROR,
          "Failed to delete clock state for node " + nodeId.getValue(),
          e);
    }
  }

  /**
   * Returns all clock states currently persisted in the store.
   *
   * <p>Each entry is reconstructed as a {@link ClockState} via
   * {@link ClockState#of(NodeId, HLCTimestamp)}.  The iteration order mirrors
   * RocksDB's internal byte-order of the keys (lexicographic on node-ID strings).
   *
   * @return mutable list of all clock states; empty if none exist
   * @throws ChronoSyncException with {@link ChronoSyncException.ErrorCode#PERSISTENCE_ERROR}
   *                             if deserialization of any entry fails
   */
  @Override
  public List<ClockState> findAllClockStates() {
    List<ClockState> states = new ArrayList<>();

    RocksIterator iterator = db.newIterator();
    try {
      for (iterator.seekToFirst(); iterator.isValid(); iterator.next()) {
        byte[] rawKey   = iterator.key();
        byte[] rawValue = iterator.value();

        String nodeIdStr = new String(rawKey, StandardCharsets.UTF_8);
        NodeId nodeId    = NodeId.of(nodeIdStr);
        HLCTimestamp timestamp = HLCTimestamp.fromBytes(rawValue);

        states.add(ClockState.of(nodeId, timestamp));
      }
    } finally {
      iterator.close();
    }

    return states;
  }

  // -------------------------------------------------------------------------
  // Private helpers
  // -------------------------------------------------------------------------

  /**
   * Converts a {@link NodeId} to its UTF-8 byte representation used as a RocksDB key.
   *
   * @param nodeId node identifier
   * @return UTF-8 encoded key bytes
   */
  private static byte[] nodeIdToKey(NodeId nodeId) {
    return nodeId.getValue().getBytes(StandardCharsets.UTF_8);
  }
}
