package com.project.crms.exception;

/**
 * Exception thrown when a quote approval action fails due to invalid state or business rules
 */
public class QuoteApprovalException extends RuntimeException {
    
    private Integer quotationId;
    private String currentStatus;

    public QuoteApprovalException(String message) {
        super(message);
    }

    public QuoteApprovalException(String message, Integer quotationId) {
        super(message);
        this.quotationId = quotationId;
    }

    public QuoteApprovalException(String message, Integer quotationId, String currentStatus) {
        super(message);
        this.quotationId = quotationId;
        this.currentStatus = currentStatus;
    }

    public QuoteApprovalException(String message, Throwable cause) {
        super(message, cause);
    }

    public Integer getQuotationId() {
        return quotationId;
    }

    public String getCurrentStatus() {
        return currentStatus;
    }
}
