package io.chronosync.presentation.rest;

import io.chronosync.application.dto.EventDto;

import java.util.Map;

/**
 * REST response DTO representing a recorded domain event.
 *
 * <p>Mirrors the fields of {@link EventDto} and provides a static factory
 * method to simplify conversion from application-layer objects. The
 * {@code timestamp} field is expressed as a {@link ClockResponse} so that
 * clients receive a fully structured HLC timestamp rather than raw numeric
 * values.</p>
 */
public final class EventResponse {

    /** Unique identifier of the event, assigned at record time. */
    private final String id;

    /** HLC timestamp assigned to this event at the moment of recording. */
    private final ClockResponse timestamp;

    /** Discriminating type label for the event (e.g. {@code "ORDER_PLACED"}). */
    private final String type;

    /** Arbitrary key-value pairs that form the event body. */
    private final Map<String, Object> payload;

    /**
     * Optional correlation identifier that links related events across service
     * boundaries. May be {@code null}.
     */
    private final String correlationId;

    /**
     * Constructs an {@code EventResponse} with all fields.
     *
     * @param id            unique event identifier
     * @param timestamp     HLC timestamp of the event
     * @param type          event type discriminator
     * @param payload       event payload map
     * @param correlationId optional correlation identifier; may be {@code null}
     */
    public EventResponse(String id,
                         ClockResponse timestamp,
                         String type,
                         Map<String, Object> payload,
                         String correlationId) {
        this.id = id;
        this.timestamp = timestamp;
        this.type = type;
        this.payload = payload;
        this.correlationId = correlationId;
    }

    /**
     * Creates an {@code EventResponse} from an application-layer
     * {@link EventDto}.
     *
     * @param dto the application-layer event DTO; must not be {@code null}
     * @return a new {@code EventResponse} populated from {@code dto}
     */
    public static EventResponse from(EventDto dto) {
        ClockResponse ts = ClockResponse.from(dto.getTimestamp());
        return new EventResponse(
                dto.getId(),
                ts,
                dto.getType(),
                dto.getPayload(),
                dto.getCorrelationId()
        );
    }

    /**
     * Returns the unique identifier of this event.
     *
     * @return event identifier string
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the HLC timestamp assigned at record time.
     *
     * @return clock response with physical, logical, and node components
     */
    public ClockResponse getTimestamp() {
        return timestamp;
    }

    /**
     * Returns the event type discriminator.
     *
     * @return event type string
     */
    public String getType() {
        return type;
    }

    /**
     * Returns the event payload map.
     *
     * @return a map of arbitrary key-value pairs
     */
    public Map<String, Object> getPayload() {
        return payload;
    }

    /**
     * Returns the optional correlation identifier.
     *
     * @return correlation identifier, or {@code null} if not set
     */
    public String getCorrelationId() {
        return correlationId;
    }

    @Override
    public String toString() {
        return "EventResponse{id='" + id
                + "', type='" + type
                + "', correlationId='" + correlationId
                + "', timestamp=" + timestamp + '}';
    }
}
