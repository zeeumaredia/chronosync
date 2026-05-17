package io.chronosync.application.dto;

import java.util.Objects;

/**
 * Command DTO for synchronising the local HLC clock with a remote timestamp.
 *
 * <p>Immutable; created via the static factory {@link #of(long, int, String)}.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class SyncClockCommand {

  private final long remotePhysical;
  private final int remoteLogical;
  private final String remoteNodeId;

  private SyncClockCommand(long remotePhysical, int remoteLogical, String remoteNodeId) {
    this.remotePhysical = remotePhysical;
    this.remoteLogical = remoteLogical;
    this.remoteNodeId = Objects.requireNonNull(remoteNodeId, "remoteNodeId must not be null");
  }

  /**
   * Creates a new {@code SyncClockCommand} from individual components.
   *
   * @param physical   remote physical wall-clock time in milliseconds since epoch
   * @param logical    remote logical counter
   * @param nodeId     remote node identifier; must not be {@code null}
   * @return new command instance
   */
  public static SyncClockCommand of(long physical, int logical, String nodeId) {
    return new SyncClockCommand(physical, logical, nodeId);
  }

  /**
   * Returns the remote physical time component.
   *
   * @return milliseconds since epoch
   */
  public long getRemotePhysical() {
    return remotePhysical;
  }

  /**
   * Returns the remote logical counter component.
   *
   * @return logical counter
   */
  public int getRemoteLogical() {
    return remoteLogical;
  }

  /**
   * Returns the remote node identifier.
   *
   * @return node ID string
   */
  public String getRemoteNodeId() {
    return remoteNodeId;
  }

  @Override
  public String toString() {
    return String.format(
        "SyncClockCommand{remotePhysical=%d, remoteLogical=%d, remoteNodeId=%s}",
        remotePhysical, remoteLogical, remoteNodeId);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof SyncClockCommand)) return false;
    SyncClockCommand that = (SyncClockCommand) o;
    return remotePhysical == that.remotePhysical
        && remoteLogical == that.remoteLogical
        && remoteNodeId.equals(that.remoteNodeId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(remotePhysical, remoteLogical, remoteNodeId);
  }
}
