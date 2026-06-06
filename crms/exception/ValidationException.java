package com.project.crms.exception;

/**
 * Custom validation exception for service and controller layer validations
 */
public class ValidationException extends RuntimeException {
    
    private String fieldName;
    private Object rejectValue;

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, String fieldName) {
        super(message);
        this.fieldName = fieldName;
    }

    public ValidationException(String message, String fieldName, Object rejectValue) {
        super(message);
        this.fieldName = fieldName;
        this.rejectValue = rejectValue;
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }

    public String getFieldName() {
        return fieldName;
    }

    public Object getRejectValue() {
        return rejectValue;
    }
}
