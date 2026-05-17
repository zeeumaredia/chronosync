package io.chronosync.application.dto;

import io.chronosync.domain.exception.ChronoSyncException;
import java.util.Objects;
import java.util.Optional;

/**
 * Command DTO for querying recorded events.
 *
 * <p>Constructed exclusively via the nested {@link Builder}. Timestamp bounds are
 * optional; when omitted the query returns all events up to {@code limit}.
 *
 * <p>Usage:
 * <pre>{@code
 * QueryEventsCommand cmd = QueryEventsCommand.builder()
 *     .fromTimestamp(fromDto)
 *     .limit(50)
 *     .build();
 * }</pre>
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class QueryEventsCommand {

  /** Default maximum number of events returned when no limit is specified. */
  public static final int DEFAULT_LIMIT = 100;

  /** Hard upper bound to prevent oversized result sets. */
  public static final int MAX_LIMIT = 10_000;

  private final Optional<HLCTimestampDto> fromTimestamp;
  private final Optional<HLCTimestampDto> toTimestamp;
  private final int limit;

  private QueryEventsCommand(Builder builder) {
    this.fromTimestamp = builder.fromTimestamp;
    this.toTimestamp = builder.toTimestamp;
    this.limit = builder.limit;
  }

  /**
   * Returns a new {@link Builder} instance.
   *
   * @return builder
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Returns the optional lower-bound timestamp for the query.
   *
   * @return optional from-timestamp
   */
  public Optional<HLCTimestampDto> getFromTimestamp() {
    return fromTimestamp;
  }

  /**
   * Returns the optional upper-bound timestamp for the query.
   *
   * @return optional to-timestamp
   */
  public Optional<HLCTimestampDto> getToTimestamp() {
    return toTimestamp;
  }

  /**
   * Returns the maximum number of events to return.
   *
   * @return result limit (1 – {@value #MAX_LIMIT})
   */
  public int getLimit() {
    return limit;
  }

  @Override
  public String toString() {
    return String.format(
        "QueryEventsCommand{from=%s, to=%s, limit=%d}",
        fromTimestamp.map(Object::toString).orElse("none"),
        toTimestamp.map(Object::toString).orElse("none"),
        limit);
  }

  /**
   * Builder for {@link QueryEventsCommand}.
   *
   * <p>The limit defaults to {@value QueryEventsCommand#DEFAULT_LIMIT} and is clamped
   * to {@value QueryEventsCommand#MAX_LIMIT} at {@link #build()} time.
   */
  public static final class Builder {

    private Optional<HLCTimestampDto> fromTimestamp = Optional.empty();
    private Optional<HLCTimestampDto> toTimestamp = Optional.empty();
    private int limit = DEFAULT_LIMIT;

    private Builder() {}

    /**
     * Sets the lower-bound timestamp (inclusive).
     *
     * @param fromTimestamp lower bound; {@code null} clears any previously set value
     * @return this builder
     */
    public Builder fromTimestamp(HLCTimestampDto fromTimestamp) {
      this.fromTimestamp = Optional.ofNullable(fromTimestamp);
      return this;
    }

    /**
     * Sets the upper-bound timestamp (inclusive).
     *
     * @param toTimestamp upper bound; {@code null} clears any previously set value
     * @return this builder
     */
    public Builder toTimestamp(HLCTimestampDto toTimestamp) {
      this.toTimestamp = Optional.ofNullable(toTimestamp);
      return this;
    }

    /**
     * Sets the result limit.
     *
     * @param limit maximum events to return; must be positive and at most {@value QueryEventsCommand#MAX_LIMIT}
     * @return this builder
     */
    public Builder limit(int limit) {
      this.limit = limit;
      return this;
    }

    /**
     * Builds and validates the {@link QueryEventsCommand}.
     *
     * @return validated command
     * @throws ChronoSyncException with {@code VALIDATION_ERROR} if limit is out of range
     */
    public QueryEventsCommand build() {
      if (limit <= 0 || limit > MAX_LIMIT) {
        throw new ChronoSyncException(
            ChronoSyncException.ErrorCode.VALIDATION_ERROR,
            String.format(
                "QueryEventsCommand limit must be between 1 and %d, was: %d", MAX_LIMIT, limit));
      }
      Objects.requireNonNull(fromTimestamp, "fromTimestamp Optional must not be null");
      Objects.requireNonNull(toTimestamp, "toTimestamp Optional must not be null");
      return new QueryEventsCommand(this);
    }
  }
}
