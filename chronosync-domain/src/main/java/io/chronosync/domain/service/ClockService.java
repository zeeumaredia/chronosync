package io.chronosync.domain.service;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;

/**
 * Domain Service for HLC operations.
 *
 * <p>Defines core clock operations without implementation details.
 * Implementations are provided in the infrastructure layer.
 *
 * <p><b>Design Pattern:</b> Domain Service, Strategy Pattern
 * <p><b>SOLID:</b> Dependency Inversion, Interface Segregation
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface ClockService {

  /**
   * Generates a new timestamp for a local event.
   *
   * @return new HLC timestamp
   */
  HLCTimestamp now();

  /**
   * Updates the local clock based on a received remote timestamp.
   *
   * <p>This should be called when receiving a message from another node
   * to maintain causal consistency.
   *
   * @param remoteTimestamp timestamp from remote node
   * @return new HLC timestamp after update
   */
  HLCTimestamp update(HLCTimestamp remoteTimestamp);

  /**
   * Gets the current timestamp without advancing the clock.
   *
   * @return current HLC timestamp
   */
  HLCTimestamp getCurrentTimestamp();

  /**
   * Gets the node ID of this clock.
   *
   * @return node identifier
   */
  NodeId getNodeId();

  /**
   * Checks if the clock's physical time is within acceptable bounds
   * of the provided reference time.
   *
   * @param referenceTimeMillis reference timestamp in milliseconds
   * @param maxDriftMillis maximum allowed drift
   * @return true if within bounds
   */
  boolean isWithinBounds(long referenceTimeMillis, long maxDriftMillis);

  /**
   * Resets the clock to a specific timestamp.
   *
   * <p><b>WARNING:</b> Use with extreme caution. This can break causality
   * if not done correctly.
   *
   * @param timestamp timestamp to reset to
   */
  void reset(HLCTimestamp timestamp);
}
