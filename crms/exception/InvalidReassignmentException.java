package com.project.crms.exception;

/**
 * Exception thrown when a reassignment operation violates business rules
 */
public class InvalidReassignmentException extends RuntimeException {
    
    private Integer entityId;
    private String reason;

    public InvalidReassignmentException(String message) {
        super(message);
    }

    public InvalidReassignmentException(String message, Integer entityId, String reason) {
        super(message);
        this.entityId = entityId;
        this.reason = reason;
    }

    public InvalidReassignmentException(String message, Throwable cause) {
        super(message, cause);
    }

    public Integer getEntityId() {
        return entityId;
    }

    public String getReason() {
        return reason;
    }
}
