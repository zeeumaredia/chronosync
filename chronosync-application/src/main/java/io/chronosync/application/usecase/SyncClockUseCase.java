package io.chronosync.application.usecase;

import io.chronosync.application.dto.HLCTimestampDto;
import io.chronosync.application.dto.SyncClockCommand;
import io.chronosync.application.port.DomainEventPublisher;
import io.chronosync.domain.model.HLCTimestamp;
import io.chronosync.domain.service.ClockService;
import java.util.Objects;

/**
 * Use case for synchronising the local HLC clock with a remote timestamp.
 *
 * <p>Converts the incoming {@link SyncClockCommand} to a domain
 * {@link HLCTimestamp}, calls {@link ClockService#update(HLCTimestamp)} to
 * advance the local clock appropriately, and returns the updated timestamp as a DTO.
 *
 * <p><b>Collaborators:</b> {@link ClockService}, {@link DomainEventPublisher}
 * <p><b>Design Pattern:</b> Use Case (Clean Architecture)
 * <p><b>SOLID:</b> Single Responsibility, Dependency Inversion
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class SyncClockUseCase {

  private final ClockService clock;
  private final DomainEventPublisher publisher;

  /**
   * Creates a new {@code SyncClockUseCase}.
   *
   * @param clock     the HLC clock service; must not be {@code null}
   * @param publisher the domain-event publishing port; must not be {@code null}
   */
  public SyncClockUseCase(ClockService clock, DomainEventPublisher publisher) {
    this.clock = Objects.requireNonNull(clock, "clock must not be null");
    this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
  }

  /**
   * Executes the clock-sync use case.
   *
   * <p>Merges the remote timestamp into the local clock and returns the
   * resulting updated timestamp.
   *
   * @param command the sync command carrying the remote timestamp; must not be {@code null}
   * @return DTO wrapping the updated local HLC timestamp
   */
  public HLCTimestampDto execute(SyncClockCommand command) {
    Objects.requireNonNull(command, "command must not be null");

    HLCTimestamp remoteTs = new HLCTimestamp(
        command.getRemotePhysical(),
        command.getRemoteLogical(),
        command.getRemoteNodeId());

    HLCTimestamp updated = clock.update(remoteTs);

    return HLCTimestampDto.from(updated);
  }
}
