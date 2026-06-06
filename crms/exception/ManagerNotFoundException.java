package com.project.crms.exception;

/**
 * Exception thrown when a manager is not found or unauthorized
 */
public class ManagerNotFoundException extends RuntimeException {
    
    private String managerIdentifier;

    public ManagerNotFoundException(String message) {
        super(message);
    }

    public ManagerNotFoundException(String message, String managerIdentifier) {
        super(message);
        this.managerIdentifier = managerIdentifier;
    }

    public ManagerNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public String getManagerIdentifier() {
        return managerIdentifier;
    }
}
