package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class SalesOrder {
            @Column(name = "currencyCode", length = 3)
            @jakarta.validation.constraints.NotBlank(message = "Currency code is required")
            @jakarta.validation.constraints.Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
            private String currencyCode;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer orderId;
    
    @NotNull(message = "Quotation ID is required")
    private Integer quotationId;
    
    @NotNull(message = "Account ID is required")
    private Integer accountId;
    
    @NotNull(message = "Order date is required")
    private LocalDate orderDate;
    
    @NotNull(message = "Order total is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Order total must be greater than 0")
    @DecimalMax(value = "999999999999999.99", message = "Order total exceeds maximum limit")
    private BigDecimal orderTotal;
    
    @NotNull(message = "Must assign to a user")
    private Integer assignedTo;

    @Enumerated(EnumType.STRING)
    private FulfillmentStatus fulfillmentStatus;

    public enum FulfillmentStatus {
        PENDING, PROCESSING, SHIPPED, COMPLETED, CANCELLED
    }

    // Getters and Setters
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public Integer getQuotationId() { return quotationId; }
    public void setQuotationId(Integer quotationId) { this.quotationId = quotationId; }
    public Integer getAccountId() { return accountId; }
    public void setAccountId(Integer accountId) { this.accountId = accountId; }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public BigDecimal getOrderTotal() { return orderTotal; }
    public void setOrderTotal(BigDecimal orderTotal) { this.orderTotal = orderTotal; }
    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }
    public FulfillmentStatus getFulfillmentStatus() { return fulfillmentStatus; }
    public void setFulfillmentStatus(FulfillmentStatus fulfillmentStatus) { this.fulfillmentStatus = fulfillmentStatus; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
}