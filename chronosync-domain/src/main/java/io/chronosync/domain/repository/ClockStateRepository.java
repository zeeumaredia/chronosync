package io.chronosync.domain.repository;

import io.chronosync.domain.model.ClockState;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for persisting and retrieving node clock states.
 *
 * <p>This is a Port in Hexagonal Architecture — the interface is defined in the
 * domain layer while implementations reside in the infrastructure layer.
 *
 * <p><b>Design Pattern:</b> Repository Pattern, Dependency Inversion
 * <p><b>SOLID:</b> Dependency Inversion, Interface Segregation
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface ClockStateRepository {

  /**
   * Persists the latest HLC timestamp for a node, replacing any existing entry.
   *
   * @param nodeId node whose clock state is being saved
   * @param timestamp current HLC timestamp to persist
   */
  void saveClockState(NodeId nodeId, HLCTimestamp timestamp);

  /**
   * Loads the persisted HLC timestamp for a node.
   *
   * @param nodeId node to look up
   * @return optional containing the timestamp if the node has a persisted state,
   *     or empty if none exists
   */
  Optional<HLCTimestamp> loadClockState(NodeId nodeId);

  /**
   * Removes the persisted clock state for a node.
   *
   * <p>No-op if the node has no existing clock state.
   *
   * @param nodeId node whose clock state should be removed
   */
  void deleteClockState(NodeId nodeId);

  /**
   * Returns all clock states currently persisted.
   *
   * @return list of all clock states; empty list if none exist
   */
  List<ClockState> findAllClockStates();
}
