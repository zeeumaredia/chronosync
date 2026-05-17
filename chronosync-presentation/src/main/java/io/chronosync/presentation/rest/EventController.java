package io.chronosync.presentation.rest;

import io.chronosync.application.dto.EventDto;
import io.chronosync.application.dto.QueryEventsCommand;
import io.chronosync.application.dto.RecordEventCommand;
import io.chronosync.application.usecase.QueryEventsUseCase;
import io.chronosync.application.usecase.RecordEventUseCase;
import io.chronosync.domain.exception.ChronoSyncException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST controller exposing domain-event recording and query operations.
 *
 * <p>All endpoints are rooted at {@code /api/v1/events} and support three
 * operations:
 * <ul>
 *   <li>{@code POST /api/v1/events}       — record a new domain event and
 *       receive its HLC-stamped representation.</li>
 *   <li>{@code GET  /api/v1/events/{id}}  — retrieve a single event by its
 *       unique identifier; returns {@code 404} if no event exists with that
 *       id.</li>
 *   <li>{@code GET  /api/v1/events}       — list events in HLC timestamp
 *       order up to an optional {@code limit} query parameter (default
 *       100).</li>
 * </ul>
 *
 * <p>The bean is wired by {@code ChronoSyncAutoConfiguration} in the
 * spring-boot-starter module under a {@code @ConditionalOnMissingBean}
 * guard, allowing applications to replace this controller with their own
 * implementation.</p>
 */
@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final RecordEventUseCase recordEventUseCase;
    private final QueryEventsUseCase queryEventsUseCase;

    /**
     * Constructs an {@code EventController} with its required use-case
     * collaborators.
     *
     * @param recordEventUseCase use case that records a new domain event and
     *                           assigns it an HLC timestamp
     * @param queryEventsUseCase use case that queries previously recorded
     *                           events by identifier or time range
     */
    public EventController(RecordEventUseCase recordEventUseCase,
                           QueryEventsUseCase queryEventsUseCase) {
        this.recordEventUseCase = recordEventUseCase;
        this.queryEventsUseCase = queryEventsUseCase;
    }

    /**
     * Records a new domain event and returns its persisted representation.
     *
     * <p>HTTP contract: {@code POST /api/v1/events} with a JSON body
     * containing {@code payload}, {@code eventType}, and an optional
     * {@code correlationId} → {@code 200 OK} with an {@link EventResponse}
     * body.</p>
     *
     * @param request the event to record; must not be {@code null}
     * @return {@code 200 OK} containing the stored event DTO
     */
    @PostMapping
    public ResponseEntity<EventResponse> recordEvent(@RequestBody EventRequest request) {
        RecordEventCommand command = RecordEventCommand.builder()
                .payload(request.getPayload())
                .eventType(request.getEventType())
                .correlationId(request.getCorrelationId())
                .build();
        EventDto dto = recordEventUseCase.execute(command);
        return ResponseEntity.ok(EventResponse.from(dto));
    }

    /**
     * Retrieves a single event by its unique identifier.
     *
     * <p>HTTP contract: {@code GET /api/v1/events/{id}} → {@code 200 OK}
     * with an {@link EventResponse} body, or {@code 404 Not Found} if no
     * event with the given identifier exists.</p>
     *
     * @param id the unique event identifier extracted from the URI path
     * @return {@code 200 OK} with the matching event, or {@code 404 Not Found}
     */
    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEvent(@PathVariable String id) {
        try {
            EventDto dto = queryEventsUseCase.findById(id);
            return ResponseEntity.ok(EventResponse.from(dto));
        } catch (ChronoSyncException ex) {
            if (ChronoSyncException.ErrorCode.EVENT_NOT_FOUND.equals(ex.getErrorCode())) {
                return ResponseEntity.notFound().build();
            }
            throw ex;
        }
    }

    /**
     * Lists recorded events in HLC timestamp order up to the requested limit.
     *
     * <p>HTTP contract: {@code GET /api/v1/events?limit=N} → {@code 200 OK}
     * with a JSON array of {@link EventResponse} objects. When {@code limit}
     * is omitted it defaults to {@code 100}. The maximum accepted value is
     * {@value QueryEventsCommand#MAX_LIMIT}.</p>
     *
     * @param limit maximum number of events to return; defaults to {@code 100}
     * @return {@code 200 OK} with a (possibly empty) list of event responses
     */
    @GetMapping
    public ResponseEntity<List<EventResponse>> listEvents(
            @RequestParam(defaultValue = "100") int limit) {
        QueryEventsCommand command = QueryEventsCommand.builder()
                .limit(limit)
                .build();
        List<EventDto> dtos = queryEventsUseCase.execute(command);
        List<EventResponse> responses = dtos.stream()
                .map(EventResponse::from)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }
}
