package com.project.crms.dto;

import com.project.crms.model.Opportunity;
import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public class SalesRepPerformanceDto {
    @NotNull(message = "ID is required")
    private Long id;
    
    @NotNull(message = "Employee ID is required")
    private Integer employeeId;
    
    @NotBlank(message = "Full name is required")
    private String fullName;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;
    
    @NotNull(message = "Assigned leads count is required")
    @Min(value = 0, message = "Assigned leads count cannot be negative")
    private int assignedLeadsCount;
    
    @NotNull(message = "Qualified leads count is required")
    @Min(value = 0, message = "Qualified leads count cannot be negative")
    private int qualifiedLeadsCount;
    
    @NotNull(message = "Active opportunities count is required")
    @Min(value = 0, message = "Active opportunities count cannot be negative")
    private int activeOpportunitiesCount;
    
    @NotNull(message = "Closed deals count is required")
    @Min(value = 0, message = "Closed deals count cannot be negative")
    private int closedDealsCount;
    
    @NotNull(message = "Total pipeline value is required")
    @DecimalMin(value = "0.0", message = "Total pipeline value cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Total pipeline value exceeds maximum limit")
    private BigDecimal totalPipelineValue;
    
    @NotNull(message = "Conversion rate is required")
    @Min(value = 0, message = "Conversion rate cannot be negative")
    @Max(value = 100, message = "Conversion rate cannot exceed 100")
    private double conversionRate;
    
    @NotNull(message = "Target progress percent is required")
    @Min(value = 0, message = "Target progress percent cannot be negative")
    @Max(value = 100, message = "Target progress percent cannot exceed 100")
    private int targetProgressPercent;
    
    private List<Opportunity> activeOpportunitiesList;
    private List<Opportunity> closedWonOpportunitiesList;
    private List<Opportunity> closedLostOpportunitiesList;
    
    @NotNull(message = "Closed deal value is required")
    @DecimalMin(value = "0.0", message = "Closed deal value cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Closed deal value exceeds maximum limit")
    private BigDecimal closedDealValue;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getEmployeeId() { return employeeId; }
    public void setEmployeeId(Integer employeeId) { this.employeeId = employeeId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public int getAssignedLeadsCount() { return assignedLeadsCount; }
    public void setAssignedLeadsCount(int assignedLeadsCount) { this.assignedLeadsCount = assignedLeadsCount; }
    public int getQualifiedLeadsCount() { return qualifiedLeadsCount; }
    public void setQualifiedLeadsCount(int qualifiedLeadsCount) { this.qualifiedLeadsCount = qualifiedLeadsCount; }
    public int getActiveOpportunitiesCount() { return activeOpportunitiesCount; }
    public void setActiveOpportunitiesCount(int activeOpportunitiesCount) { this.activeOpportunitiesCount = activeOpportunitiesCount; }
    public int getClosedDealsCount() { return closedDealsCount; }
    public void setClosedDealsCount(int closedDealsCount) { this.closedDealsCount = closedDealsCount; }
    public BigDecimal getTotalPipelineValue() { return totalPipelineValue; }
    public void setTotalPipelineValue(BigDecimal totalPipelineValue) { this.totalPipelineValue = totalPipelineValue; }
    public double getConversionRate() { return conversionRate; }
    public void setConversionRate(double conversionRate) { this.conversionRate = conversionRate; }
    public int getTargetProgressPercent() { return targetProgressPercent; }
    public void setTargetProgressPercent(int targetProgressPercent) { this.targetProgressPercent = targetProgressPercent; }
    public List<Opportunity> getActiveOpportunitiesList() { return activeOpportunitiesList; }
    public void setActiveOpportunitiesList(List<Opportunity> activeOpportunitiesList) { this.activeOpportunitiesList = activeOpportunitiesList; }
    public List<Opportunity> getClosedWonOpportunitiesList() { return closedWonOpportunitiesList; }
    public void setClosedWonOpportunitiesList(List<Opportunity> closedWonOpportunitiesList) { this.closedWonOpportunitiesList = closedWonOpportunitiesList; }
    public List<Opportunity> getClosedLostOpportunitiesList() { return closedLostOpportunitiesList; }
    public void setClosedLostOpportunitiesList(List<Opportunity> closedLostOpportunitiesList) { this.closedLostOpportunitiesList = closedLostOpportunitiesList; }
    public BigDecimal getClosedDealValue() { return closedDealValue; }
    public void setClosedDealValue(BigDecimal closedDealValue) { this.closedDealValue = closedDealValue; }
}