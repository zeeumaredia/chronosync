package io.chronosync.application.dto;

import io.chronosync.domain.model.HLCTimestamp;
import java.time.Instant;
import java.util.Objects;

/**
 * Immutable Data Transfer Object for {@link HLCTimestamp}.
 *
 * <p>Used to carry HLC timestamp data across application layer boundaries without
 * exposing the domain model directly to callers. Conversions to and from the domain
 * type are provided by static factory methods.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class HLCTimestampDto {

  private final long physical;
  private final int logical;
  private final String nodeId;

  /**
   * Creates a new {@code HLCTimestampDto}.
   *
   * @param physical physical wall-clock time in milliseconds since epoch
   * @param logical  logical counter component
   * @param nodeId   originating node identifier; must not be {@code null}
   */
  public HLCTimestampDto(long physical, int logical, String nodeId) {
    this.physical = physical;
    this.logical = logical;
    this.nodeId = Objects.requireNonNull(nodeId, "nodeId must not be null");
  }

  /**
   * Creates an {@code HLCTimestampDto} from a domain {@link HLCTimestamp}.
   *
   * @param domain the domain timestamp; must not be {@code null}
   * @return corresponding DTO
   */
  public static HLCTimestampDto from(HLCTimestamp domain) {
    Objects.requireNonNull(domain, "domain timestamp must not be null");
    return new HLCTimestampDto(domain.getPhysical(), domain.getLogical(), domain.getNodeId());
  }

  /**
   * Converts this DTO back to a domain {@link HLCTimestamp}.
   *
   * @return domain timestamp equivalent to this DTO
   */
  public HLCTimestamp toDomain() {
    return new HLCTimestamp(physical, logical, nodeId);
  }

  /**
   * Returns the physical wall-clock component in milliseconds since epoch.
   *
   * @return physical time
   */
  public long getPhysical() {
    return physical;
  }

  /**
   * Returns the logical counter component.
   *
   * @return logical counter
   */
  public int getLogical() {
    return logical;
  }

  /**
   * Returns the originating node identifier.
   *
   * @return node ID string
   */
  public String getNodeId() {
    return nodeId;
  }

  /**
   * Returns a human-readable representation using the same format as
   * {@link HLCTimestamp#toReadableString()}.
   *
   * @return formatted string with ISO-8601 physical time, logical counter, and node ID prefix
   */
  @Override
  public String toString() {
    return String.format(
        "HLC{time=%s, logical=%d, node=%s}",
        Instant.ofEpochMilli(physical),
        logical,
        nodeId.substring(0, Math.min(8, nodeId.length())));
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof HLCTimestampDto)) return false;
    HLCTimestampDto that = (HLCTimestampDto) o;
    return physical == that.physical && logical == that.logical && nodeId.equals(that.nodeId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(physical, logical, nodeId);
  }
}
