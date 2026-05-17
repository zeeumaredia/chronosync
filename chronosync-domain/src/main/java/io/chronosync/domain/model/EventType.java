package io.chronosync.domain.model;

/**
 * Enumeration of event types in the system.
 *
 * <p><b>Design Pattern:</b> Type-Safe Enum
 * <p><b>SOLID:</b> Open/Closed - new types can be added without modifying existing code
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public enum EventType {
  /** Business domain event (user actions, state changes). */
  DOMAIN_EVENT("domain.event"),

  /** System-level event (clock sync, node join/leave). */
  SYSTEM_EVENT("system.event"),

  /** Transaction-related event (begin, commit, rollback). */
  TRANSACTION_EVENT("transaction.event"),

  /** Conflict resolution event. */
  CONFLICT_EVENT("conflict.event"),

  /** Diagnostic/audit event. */
  AUDIT_EVENT("audit.event");

  private final String code;

  EventType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EventType fromCode(String code) {
    for (EventType type : values()) {
      if (type.code.equals(code)) {
        return type;
      }
    }
    throw new IllegalArgumentException("Unknown event type code: " + code);
  }
}
