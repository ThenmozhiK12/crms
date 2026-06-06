package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;

@Entity
@Table(name = "Quotation")
public class Quotation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer quotationId;

    @NotNull(message = "Opportunity ID is required")
    private Integer opportunityId;
    private LocalDateTime quoteDate; 
    @Column(name = "currencyCode", length = 3)
    @jakarta.validation.constraints.NotBlank(message = "Currency code is required")
    @jakarta.validation.constraints.Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
    private String currencyCode;
    
    @NotNull(message = "Valid until date is required")
    private java.time.LocalDate validUntil;
    
    @NotNull(message = "Subtotal is required")
    @DecimalMin(value = "0.0", message = "Subtotal cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Subtotal exceeds maximum limit")
    private BigDecimal subtotal;
    
    @NotNull(message = "Discount is required")
    @DecimalMin(value = "0.0", message = "Discount cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Discount exceeds maximum limit")
    private BigDecimal discount;
    
    @NotNull(message = "Tax is required")
    @DecimalMin(value = "0.0", message = "Tax cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Tax exceeds maximum limit")
    private BigDecimal tax;
    
    @NotNull(message = "Total is required")
    @DecimalMin(value = "0.0", message = "Total cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Total exceeds maximum limit")
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 50) // Explicitly set a safe length limit
    @NotNull(message = "Quote status is required")
    private QuoteStatus status;

    @NotNull(message = "Version number is required")
    @Min(value = 1, message = "Version number must be at least 1")
    private Integer versionNumber;

    @Column(columnDefinition = "TEXT")
    @Size(max = 2000, message = "Manager notes cannot exceed 2000 characters")
    private String managerNotes;

    @Column(columnDefinition = "TEXT")
    @Size(max = 2000, message = "Customer notes cannot exceed 2000 characters")
    private String customerNotes;

    public enum QuoteStatus {
        DRAFT, PENDING_REVIEW, REVIEWED, APPROVED, SENT, REJECTED
    }

    @PrePersist
    public void initMetadataAndCalculate() {
        if (this.quoteDate == null) {
            this.quoteDate = LocalDateTime.now();
        }
        calculateTotal();
    }

    @PreUpdate
    public void calculateTotal() {
        BigDecimal base = subtotal != null ? subtotal : BigDecimal.ZERO;
        BigDecimal disc = discount != null ? discount : BigDecimal.ZERO;
        BigDecimal tx = tax != null ? tax : BigDecimal.ZERO;
        this.total = base.subtract(disc).add(tx);
    }

    // Getters and Setters
    public Integer getQuotationId() { return quotationId; }
    public void setQuotationId(Integer quotationId) { this.quotationId = quotationId; }
    public Integer getOpportunityId() { return opportunityId; }
    public void setOpportunityId(Integer opportunityId) { this.opportunityId = opportunityId; }
    public LocalDateTime getQuoteDate() { return quoteDate; }
    public void setQuoteDate(LocalDateTime quoteDate) { this.quoteDate = quoteDate; }
    public java.time.LocalDate getValidUntil() { return validUntil; }
    public void setValidUntil(java.time.LocalDate validUntil) { this.validUntil = validUntil; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
    public BigDecimal getTax() { return tax; }
    public void setTax(BigDecimal tax) { this.tax = tax; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public QuoteStatus getStatus() { return status; }
    public void setStatus(QuoteStatus status) { this.status = status; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getManagerNotes() { return managerNotes; }
    public void setManagerNotes(String managerNotes) { this.managerNotes = managerNotes; }
    public String getCustomerNotes() { return customerNotes; }
    public void setCustomerNotes(String customerNotes) { this.customerNotes = customerNotes; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
}