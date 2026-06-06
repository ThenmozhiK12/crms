package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class PaymentLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer paymentLogId;

    @NotNull(message = "Invoice ID is required")
    private Integer invoiceId;
    
    @NotNull(message = "Amount paid is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount paid must be greater than 0")
    @DecimalMax(value = "999999999999999.99", message = "Amount paid exceeds maximum limit")
    private BigDecimal amountPaid;
    
    @NotNull(message = "Payment date is required")
    private LocalDateTime paymentDate;
    
    @Size(max = 500, message = "Remarks cannot exceed 500 characters")
    private String remarks;

    // Getters and Setters
    public Integer getPaymentLogId() { return paymentLogId; }
    public void setPaymentLogId(Integer paymentLogId) { this.paymentLogId = paymentLogId; }
    public Integer getInvoiceId() { return invoiceId; }
    public void setInvoiceId(Integer invoiceId) { this.invoiceId = invoiceId; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
