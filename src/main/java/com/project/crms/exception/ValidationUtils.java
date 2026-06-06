package com.project.crms.exception;

import java.util.regex.Pattern;

/**
 * Utility class for validation logic used across service and controller layers
 */
public class ValidationUtils {

    // Email pattern
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    // Phone pattern: 7-20 characters with digits, spaces, hyphens, plus, parentheses
    private static final Pattern PHONE_PATTERN = 
        Pattern.compile("^[\\d\\s\\-\\+\\(\\)]{7,20}$");

    // Currency code pattern: 3 uppercase letters
    private static final Pattern CURRENCY_PATTERN = 
        Pattern.compile("^[A-Z]{3}$");

    /**
     * Validates that a string is not null or blank
     */
    public static void validateNotBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " cannot be null or blank", fieldName, value);
        }
    }

    /**
     * Validates that an object is not null
     */
    public static void validateNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " cannot be null", fieldName, null);
        }
    }

    /**
     * Validates string length
     */
    public static void validateStringLength(String value, int minLength, int maxLength, String fieldName) {
        validateNotBlank(value, fieldName);
        if (value.length() < minLength || value.length() > maxLength) {
            throw new ValidationException(
                fieldName + " must be between " + minLength + " and " + maxLength + " characters",
                fieldName, value
            );
        }
    }

    /**
     * Validates email format
     */
    public static void validateEmail(String email) {
        validateNotBlank(email, "email");
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Invalid email format", "email", email);
        }
    }

    /**
     * Validates phone number format
     */
    public static void validatePhone(String phone) {
        validateNotBlank(phone, "phone");
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new ValidationException("Phone number format is invalid", "phone", phone);
        }
    }

    /**
     * Validates currency code format (ISO 4217)
     */
    public static void validateCurrency(String currency) {
        validateNotBlank(currency, "currency");
        if (!CURRENCY_PATTERN.matcher(currency).matches()) {
            throw new ValidationException("Currency code must be exactly 3 uppercase letters (ISO 4217)", "currency", currency);
        }
    }

    /**
     * Validates that an ID is positive
     */
    public static void validatePositiveId(Integer id, String fieldName) {
        validateNotNull(id, fieldName);
        if (id <= 0) {
            throw new ValidationException(fieldName + " must be a positive number", fieldName, id);
        }
    }

    /**
     * Validates enum value
     */
    public static <E extends Enum<E>> void validateEnum(String value, Class<E> enumClass, String fieldName) {
        validateNotBlank(value, fieldName);
        try {
            Enum.valueOf(enumClass, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException(
                fieldName + " must be one of the valid values",
                fieldName, value
            );
        }
    }

    /**
     * Validates a string against a custom regex pattern
     */
    public static void validatePattern(String value, Pattern pattern, String fieldName, String message) {
        validateNotBlank(value, fieldName);
        if (!pattern.matcher(value).matches()) {
            throw new ValidationException(message, fieldName, value);
        }
    }

    /**
     * Validates that a numeric value is within a range
     */
    public static void validateRange(int value, int min, int max, String fieldName) {
        if (value < min || value > max) {
            throw new ValidationException(
                fieldName + " must be between " + min + " and " + max,
                fieldName, value
            );
        }
    }
}
