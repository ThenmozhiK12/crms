package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Future;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "Opportunity")
public class Opportunity {
            @Column(name = "domain", length = 100)
            private String domain;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "opportunityId")
    private Integer opportunityId;

    @Column(name = "leadId", nullable = false)
    @NotNull(message = "Lead ID is required")
    private Integer leadId;

    @Column(name = "assignedTo", nullable = false)
    @NotNull(message = "Must assign to a user")
    private Integer assignedTo; 

    @NotBlank(message = "Opportunity name is required")
    @Size(min = 2, max = 150, message = "Name must be between 2 and 150 characters")
    private String name;
    
    @Column(name = "currencyCode", length = 3)
    @NotBlank(message = "Currency code is required")
    @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
    private String currencyCode;

    @Column(name = "value", precision = 15, scale = 2)
    @NotNull(message = "Opportunity value is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Value must be greater than 0")
    @DecimalMax(value = "999999999999999.99", message = "Value exceeds maximum limit")
    private BigDecimal value;

    @NotBlank(message = "Stage is required")
    @Size(min = 2, max = 50, message = "Stage must be between 2 and 50 characters")
    private String stage; // PROSPECTING, PROPOSAL, NEGOTIATION, CLOSED_WON, CLOSED_LOST

    @Column(name = "closeProbability")
    @NotNull(message = "Close probability is required")
    @Min(value = 0, message = "Close probability must be at least 0")
    @Max(value = 100, message = "Close probability cannot exceed 100")
    private Integer closeProbability;

    @Column(name = "expectedCloseDate")
    @NotNull(message = "Expected close date is required")
    @Future(message = "Expected close date must be in the future")
    private LocalDate expectedCloseDate;

    @Transient 
    private String companyName;

    public Opportunity() {}

    // Getters and Setters
            public String getDomain() { return domain; }
            public void setDomain(String domain) { this.domain = domain; }
    public Integer getOpportunityId() { return opportunityId; }
    public void setOpportunityId(Integer opportunityId) { this.opportunityId = opportunityId; }

    public Integer getLeadId() { return leadId; }
    public void setLeadId(Integer leadId) { this.leadId = leadId; }

    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }

    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }

    public Integer getCloseProbability() { return closeProbability; }
    public void setCloseProbability(Integer closeProbability) { this.closeProbability = closeProbability; }

    public LocalDate getExpectedCloseDate() { return expectedCloseDate; }
    public void setExpectedCloseDate(LocalDate expectedCloseDate) { this.expectedCloseDate = expectedCloseDate; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
}