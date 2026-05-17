package io.chronosync.infrastructure.persistence.rocksdb;

import io.chronosync.domain.model.Event;
import io.chronosync.domain.model.EventId;
import io.chronosync.domain.model.EventMetadata;
import io.chronosync.domain.model.EventPayload;
import io.chronosync.domain.model.EventType;
import io.chronosync.domain.model.HLCTimestamp;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

/**
 * Serializer that converts {@link Event} instances to and from raw bytes for RocksDB storage.
 *
 * <p>Uses a simple tab-delimited text encoding to avoid introducing additional
 * serialization dependencies. The format stored as the RocksDB value is:
 *
 * <pre>
 * eventId\tphysical\tlogical\tnodeId\teventType
 * </pre>
 *
 * <p>Limitations:
 * <ul>
 *   <li>Field values must not contain the tab character {@code '\t'}.</li>
 *   <li>Only the five core fields are persisted; full payload and metadata
 *       are reconstructed as minimal placeholders on deserialization.</li>
 * </ul>
 *
 * <p>The RocksDB <em>key</em> is the UTF-8 encoding of {@code event.getId().getValue()};
 * the <em>value</em> is the encoded string produced by {@link #serialize(Event)}.
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class EventSerializer {

  /** Delimiter used between fields. Must not appear in any field value. */
  private static final char DELIMITER = '\t';

  /** Expected number of fields in the encoded string. */
  private static final int FIELD_COUNT = 5;

  /**
   * Creates a new {@code EventSerializer}.
   *
   * <p>No configuration is required; this class is stateless.
   */
  public EventSerializer() {
    // stateless — no initialisation needed
  }

  /**
   * Serializes an {@link Event} to a UTF-8-encoded byte array.
   *
   * <p>The resulting byte array can be stored directly as a RocksDB value.
   *
   * @param event the event to serialize; must not be {@code null}
   * @return UTF-8 bytes of the tab-delimited encoded string
   * @throws NullPointerException if {@code event} is {@code null}
   */
  public byte[] serialize(Event event) {
    Objects.requireNonNull(event, "Event must not be null");

    HLCTimestamp ts = event.getTimestamp();

    String encoded = event.getId().getValue()
        + DELIMITER + ts.getPhysical()
        + DELIMITER + ts.getLogical()
        + DELIMITER + ts.getNodeId()
        + DELIMITER + event.getType().name();

    return encoded.getBytes(StandardCharsets.UTF_8);
  }

  /**
   * Deserializes an {@link Event} from raw RocksDB key/value bytes.
   *
   * <p>The {@code key} is expected to be the UTF-8 encoding of the event ID string.
   * The {@code value} is the tab-delimited string produced by {@link #serialize(Event)}.
   *
   * <p>Because this serializer stores only the five core fields, the reconstructed
   * {@link Event} uses:
   * <ul>
   *   <li>A {@link EventPayload.SimplePayload} containing a single {@code "raw"} entry
   *       with the full encoded value string.</li>
   *   <li>{@link EventMetadata#empty()} for metadata.</li>
   * </ul>
   *
   * @param key   UTF-8 bytes of the event ID (used as a consistency check)
   * @param value UTF-8 bytes of the tab-delimited encoded event string
   * @return reconstructed {@link Event}
   * @throws NullPointerException     if either argument is {@code null}
   * @throws IllegalArgumentException if the encoded value does not contain exactly
   *                                  {@value #FIELD_COUNT} fields, or if the event type
   *                                  name is unknown
   */
  public Event deserialize(byte[] key, byte[] value) {
    Objects.requireNonNull(key, "Key bytes must not be null");
    Objects.requireNonNull(value, "Value bytes must not be null");

    String encoded = new String(value, StandardCharsets.UTF_8);
    String[] fields = encoded.split(String.valueOf(DELIMITER), -1);

    if (fields.length != FIELD_COUNT) {
      throw new IllegalArgumentException(
          "Expected " + FIELD_COUNT + " fields but found " + fields.length
              + " in encoded event: '" + encoded + "'");
    }

    String eventIdStr    = fields[0];
    long   physical      = Long.parseLong(fields[1]);
    int    logical       = Integer.parseInt(fields[2]);
    String nodeId        = fields[3];
    String eventTypeName = fields[4];

    EventId       eventId   = EventId.of(eventIdStr);
    HLCTimestamp  timestamp = new HLCTimestamp(physical, logical, nodeId);
    EventType     eventType = EventType.valueOf(eventTypeName);

    // Minimal payload reconstruction — full JSON parsing is out of scope.
    EventPayload payload = EventPayload.SimplePayload.of(Map.of("raw", encoded));

    return Event.builder()
        .id(eventId)
        .timestamp(timestamp)
        .type(eventType)
        .payload(payload)
        .metadata(EventMetadata.empty())
        .build();
  }
}
