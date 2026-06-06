package com.project.crms.dto;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public class DashboardDataDto {
    @NotNull(message = "Total pipeline is required")
    @DecimalMin(value = "0.0", message = "Total pipeline cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Total pipeline exceeds maximum limit")
    public BigDecimal totalPipeline;
    
    @NotNull(message = "Total won is required")
    @DecimalMin(value = "0.0", message = "Total won cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Total won exceeds maximum limit")
    public BigDecimal totalWon;
    
    @NotNull(message = "Win rate is required")
    @Min(value = 0, message = "Win rate cannot be negative")
    @Max(value = 100, message = "Win rate cannot exceed 100")
    public double winRate;
    
    @NotNull(message = "Average deal size is required")
    @DecimalMin(value = "0.0", message = "Average deal size cannot be negative")
    @DecimalMax(value = "999999999999999.99", message = "Average deal size exceeds maximum limit")
    public BigDecimal avgDealSize;
    
    @NotNull(message = "Top reps list is required")
    public List<SalesRepPerformanceDto> topReps;
    
    @NotNull(message = "Stage counts list is required")
    public List<Long> stageCounts;
    
    @NotNull(message = "Stage labels list is required")
    public List<String> stageLabels;
}