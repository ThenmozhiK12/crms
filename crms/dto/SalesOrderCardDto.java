package com.project.crms.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Size;

public class SalesOrderCardDto {
    @NotNull(message = "Order ID is required")
    private Integer orderId;
    
    @NotBlank(message = "Company name is required")
    @Size(min = 2, max = 150, message = "Company name must be between 2 and 150 characters")
    private String companyName;
    
    @NotBlank(message = "Service name is required")
    @Size(min = 2, max = 100, message = "Service name must be between 2 and 100 characters")
    private String serviceName;
    
    @NotNull(message = "Order date is required")
    private LocalDate orderDate;
    
    @NotNull(message = "Order total is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Order total must be greater than 0")
    @DecimalMax(value = "999999999999999.99", message = "Order total exceeds maximum limit")
    private BigDecimal orderTotal;
    
    @NotBlank(message = "Fulfillment status is required")
    @Size(min = 2, max = 50, message = "Fulfillment status must be between 2 and 50 characters")
    private String fulfillmentStatus;
    
    private boolean invoiceGenerated;
    
    @NotNull(message = "Amount paid is required")
    @DecimalMin(value = "0.0", message = "Amount paid cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Amount paid exceeds maximum limit")
    private BigDecimal amountPaid;
    
    @NotBlank(message = "Payment status is required")
    @Size(min = 2, max = 50, message = "Payment status must be between 2 and 50 characters")
    private String paymentStatus;

    // Getters and Setters
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public BigDecimal getOrderTotal() { return orderTotal; }
    public void setOrderTotal(BigDecimal orderTotal) { this.orderTotal = orderTotal; }
    public String getFulfillmentStatus() { return fulfillmentStatus; }
    public void setFulfillmentStatus(String fulfillmentStatus) { this.fulfillmentStatus = fulfillmentStatus; }
    public boolean isInvoiceGenerated() { return invoiceGenerated; }
    public void setInvoiceGenerated(boolean invoiceGenerated) { this.invoiceGenerated = invoiceGenerated; }
    public BigDecimal getAmountPaid() { return amountPaid != null ? amountPaid : BigDecimal.ZERO; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
}
