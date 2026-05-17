package io.chronosync.domain.event;

import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.model.NodeId;

/**
 * Domain event published when the HLC is updated.
 *
 * <p>This event is useful for observability and debugging clock behavior.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class ClockUpdated extends DomainEvent {

  private final HLCTimestamp previousTimestamp;
  private final HLCTimestamp newTimestamp;
  private final UpdateReason reason;

  public ClockUpdated(
      NodeId sourceNode,
      HLCTimestamp previousTimestamp,
      HLCTimestamp newTimestamp,
      UpdateReason reason) {
    super(newTimestamp, sourceNode);
    this.previousTimestamp = previousTimestamp;
    this.newTimestamp = newTimestamp;
    this.reason = reason;
  }

  @Override
  public String getEventType() {
    return "ClockUpdated";
  }

  public HLCTimestamp getPreviousTimestamp() {
    return previousTimestamp;
  }

  public HLCTimestamp getNewTimestamp() {
    return newTimestamp;
  }

  public UpdateReason getReason() {
    return reason;
  }

  public enum UpdateReason {
    LOCAL_EVENT,
    REMOTE_SYNC,
    MANUAL_RESET
  }
}
