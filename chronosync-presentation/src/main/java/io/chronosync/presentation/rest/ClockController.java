package io.chronosync.presentation.rest;

import io.chronosync.application.dto.HLCTimestampDto;
import io.chronosync.application.dto.SyncClockCommand;
import io.chronosync.application.usecase.GenerateTimestampUseCase;
import io.chronosync.application.usecase.SyncClockUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing Hybrid Logical Clock operations.
 *
 * <p>Provides two endpoints under the base path {@code /api/v1/clock}:
 * <ul>
 *   <li>{@code GET  /api/v1/clock/time}  — returns the current HLC timestamp
 *       for this node.</li>
 *   <li>{@code POST /api/v1/clock/sync}  — advances the local clock by
 *       merging it with a remote HLC timestamp supplied in the request
 *       body.</li>
 * </ul>
 *
 * <p>Spring annotations ({@code @RestController}, {@code @RequestMapping})
 * are declared directly on this class. The bean itself is created by the
 * {@code ChronoSyncAutoConfiguration} class in the spring-boot-starter
 * module using a {@code @ConditionalOnMissingBean} guard, so callers can
 * replace the default binding by declaring their own bean of this type.</p>
 */
@RestController
@RequestMapping("/api/v1/clock")
public class ClockController {

    private final GenerateTimestampUseCase generateTimestampUseCase;
    private final SyncClockUseCase syncClockUseCase;

    /**
     * Constructs a {@code ClockController} with its required use-case
     * collaborators.
     *
     * @param generateTimestampUseCase use case that reads the current HLC
     *                                 timestamp from the local clock node
     * @param syncClockUseCase         use case that advances the local clock
     *                                 by merging a remote HLC timestamp
     */
    public ClockController(GenerateTimestampUseCase generateTimestampUseCase,
                           SyncClockUseCase syncClockUseCase) {
        this.generateTimestampUseCase = generateTimestampUseCase;
        this.syncClockUseCase = syncClockUseCase;
    }

    /**
     * Returns the current Hybrid Logical Clock timestamp for this node.
     *
     * <p>HTTP contract: {@code GET /api/v1/clock/time} → {@code 200 OK}
     * with a JSON body containing {@code physical}, {@code logical}, and
     * {@code nodeId} fields.</p>
     *
     * @return the current HLC timestamp wrapped in a {@link ClockResponse}
     */
    @GetMapping("/time")
    public ClockResponse getCurrentTime() {
        HLCTimestampDto dto = generateTimestampUseCase.execute();
        return ClockResponse.from(dto);
    }

    /**
     * Merges the supplied remote HLC timestamp into the local clock and
     * returns the resulting advanced timestamp.
     *
     * <p>HTTP contract: {@code POST /api/v1/clock/sync} with a JSON body
     * containing {@code physical}, {@code logical}, and {@code nodeId}
     * fields → {@code 200 OK} with the updated HLC timestamp.</p>
     *
     * @param request the remote clock state to merge; must not be {@code null}
     * @return the updated local HLC timestamp after the sync operation
     */
    @PostMapping("/sync")
    public ClockResponse syncClock(@RequestBody ClockRequest request) {
        SyncClockCommand command = SyncClockCommand.of(
                request.getPhysical(),
                request.getLogical(),
                request.getNodeId()
        );
        HLCTimestampDto dto = syncClockUseCase.execute(command);
        return ClockResponse.from(dto);
    }
}
