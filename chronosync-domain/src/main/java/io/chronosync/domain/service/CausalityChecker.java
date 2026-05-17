package io.chronosync.domain.service;

import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.HLCTimestamp;
import java.util.List;

/**
 * Domain Service for verifying causal relationships between HLC timestamps and events.
 *
 * <p>In a distributed system, understanding whether one event happened before another
 * (or whether two events are concurrent) is fundamental to maintaining consistency.
 * This service encapsulates that reasoning in the domain layer, independent of
 * any transport or persistence concern.
 *
 * <p><b>Design Pattern:</b> Domain Service
 * <p><b>SOLID:</b> Single Responsibility, Dependency Inversion
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface CausalityChecker {

  /**
   * Determines whether {@code ts1} happened before {@code ts2}.
   *
   * <p>Uses the total ordering defined by {@link HLCTimestamp#compareTo} to
   * establish a strict happens-before relationship.
   *
   * @param ts1 earlier candidate timestamp
   * @param ts2 later candidate timestamp
   * @return {@code true} if {@code ts1} strictly happened before {@code ts2}
   */
  boolean happensBefore(HLCTimestamp ts1, HLCTimestamp ts2);

  /**
   * Determines whether two timestamps are concurrent.
   *
   * <p>Two timestamps are concurrent when neither happened before the other.
   *
   * @param ts1 first timestamp
   * @param ts2 second timestamp
   * @return {@code true} if the timestamps are concurrent
   */
  boolean areConcurrent(HLCTimestamp ts1, HLCTimestamp ts2);

  /**
   * Checks whether a list of events violates causal order.
   *
   * <p>The list is considered causally valid when every event's timestamp is
   * greater than or equal to (in HLC total order) the timestamp of the
   * preceding event. Returns {@code true} if any adjacent pair violates this
   * invariant.
   *
   * @param events ordered list of events to validate
   * @return {@code true} if the list is NOT in causal order
   */
  boolean violatesCausality(List<Event> events);
}
