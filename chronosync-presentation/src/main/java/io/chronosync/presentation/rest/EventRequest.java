package io.chronosync.presentation.rest;

import java.util.Map;

/**
 * REST request DTO for recording a new domain event.
 *
 * <p>Carries the arbitrary key-value payload, a discriminating event type
 * string, and an optional correlation identifier that links related events
 * across services.</p>
 */
public final class EventRequest {

    /**
     * Arbitrary key-value pairs describing the event body.
     * Values may be any JSON-compatible type.
     */
    private final Map<String, Object> payload;

    /** Discriminating type label for the event (e.g. {@code "ORDER_PLACED"}). */
    private final String eventType;

    /**
     * Optional correlation identifier used to group related events across
     * service boundaries. May be {@code null} when not applicable.
     */
    private final String correlationId;

    /**
     * Constructs an {@code EventRequest} with the given fields.
     *
     * @param payload       event payload; must not be {@code null}
     * @param eventType     event type discriminator; must not be {@code null}
     * @param correlationId optional correlation identifier; may be {@code null}
     */
    public EventRequest(Map<String, Object> payload, String eventType, String correlationId) {
        this.payload = payload;
        this.eventType = eventType;
        this.correlationId = correlationId;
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
     * Returns the event type discriminator.
     *
     * @return event type string
     */
    public String getEventType() {
        return eventType;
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
        return "EventRequest{eventType='" + eventType
                + "', correlationId='" + correlationId
                + "', payload=" + payload + '}';
    }
}
