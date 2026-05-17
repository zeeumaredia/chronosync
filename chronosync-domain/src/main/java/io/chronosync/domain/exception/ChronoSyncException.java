package io.chronosync.domain.exception;

/**
 * Base exception for all ChronoSync domain exceptions.
 *
 * <p>All domain-specific exceptions should extend this class.
 *
 * <p><b>Design Pattern:</b> Exception Hierarchy
 * <p><b>SOLID:</b> Single Responsibility, Liskov Substitution
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public class ChronoSyncException extends RuntimeException {

  private final ErrorCode errorCode;

  public ChronoSyncException(String message) {
    super(message);
    this.errorCode = ErrorCode.GENERAL_ERROR;
  }

  public ChronoSyncException(String message, Throwable cause) {
    super(message, cause);
    this.errorCode = ErrorCode.GENERAL_ERROR;
  }

  public ChronoSyncException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  public ChronoSyncException(ErrorCode errorCode, String message, Throwable cause) {
    super(message, cause);
    this.errorCode = errorCode;
  }

  public ErrorCode getErrorCode() {
    return errorCode;
  }

  /** Error codes for categorizing exceptions. */
  public enum ErrorCode {
    GENERAL_ERROR("CS-000"),
    CLOCK_DRIFT("CS-001"),
    CAUSALITY_VIOLATION("CS-002"),
    INVALID_TIMESTAMP("CS-003"),
    EVENT_NOT_FOUND("CS-004"),
    PERSISTENCE_ERROR("CS-005"),
    NETWORK_ERROR("CS-006"),
    CONFLICT_DETECTED("CS-007"),
    VALIDATION_ERROR("CS-008");

    private final String code;

    ErrorCode(String code) {
      this.code = code;
    }

    public String getCode() {
      return code;
    }
  }
}
