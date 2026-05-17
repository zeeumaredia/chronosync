package io.chronosync.application.usecase;

import io.chronosync.application.dto.HLCTimestampDto;
import io.chronosync.domain.service.ClockService;
import java.util.Objects;

/**
 * Use case for generating a new HLC timestamp.
 *
 * <p>Advances the local clock by calling {@link ClockService#now()} and wraps
 * the resulting domain timestamp in a transfer object suitable for returning to
 * callers outside the domain layer.
 *
 * <p><b>Collaborators:</b> {@link ClockService}
 * <p><b>Design Pattern:</b> Use Case (Clean Architecture), Command
 * <p><b>SOLID:</b> Single Responsibility
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class GenerateTimestampUseCase {

  private final ClockService clock;

  /**
   * Creates a new {@code GenerateTimestampUseCase}.
   *
   * @param clock the HLC clock service; must not be {@code null}
   */
  public GenerateTimestampUseCase(ClockService clock) {
    this.clock = Objects.requireNonNull(clock, "clock must not be null");
  }

  /**
   * Generates a new HLC timestamp by advancing the local clock.
   *
   * @return DTO wrapping the freshly generated {@link io.chronosync.domain.model.HLCTimestamp}
   */
  public HLCTimestampDto execute() {
    return HLCTimestampDto.from(clock.now());
  }
}
