package io.chronosync.domain.service;

import io.chronosync.domain.model.Event;

/**
 * Domain Service for resolving conflicts between concurrent events.
 *
 * <p>Two events conflict when they are concurrent (no causal ordering) and
 * modify the same logical resource. Implementations apply the chosen
 * {@link ConflictResolutionStrategy} to produce a single canonical event.
 *
 * <p><b>Design Pattern:</b> Domain Service, Strategy Pattern
 * <p><b>SOLID:</b> Dependency Inversion, Interface Segregation
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public interface ConflictResolver {

  /**
   * Resolves two conflicting events into a single canonical event.
   *
   * @param event1 first conflicting event
   * @param event2 second conflicting event
   * @param strategy resolution strategy to apply
   * @return the winning or merged event
   */
  Event resolve(Event event1, Event event2, ConflictResolutionStrategy strategy);

  /**
   * Determines whether two events are in conflict.
   *
   * <p>Events conflict when they are concurrent (no causal relationship established
   * by their HLC timestamps) and semantically overlap.
   *
   * @param event1 first event to inspect
   * @param event2 second event to inspect
   * @return {@code true} if the events are concurrent and conflict
   */
  boolean isConflict(Event event1, Event event2);

  /**
   * Strategy used to resolve a conflict between two concurrent events.
   *
   * <p>The choice of strategy is a domain-level policy decision and should be
   * configured per aggregate type or operation kind.
   */
  enum ConflictResolutionStrategy {

    /**
     * The event with the later HLC timestamp wins.
     *
     * <p>Simple, low-overhead strategy suitable for last-writer-wins semantics.
     */
    LAST_WRITE_WINS,

    /**
     * The event with the earlier HLC timestamp wins.
     *
     * <p>Preserves the original write when a later conflicting update arrives.
     */
    FIRST_WRITE_WINS,

    /**
     * The two events are merged into a single event.
     *
     * <p>Requires domain-specific merge logic in the implementation.
     */
    MERGE
  }
}
