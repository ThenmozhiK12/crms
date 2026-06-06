package com.project.crms.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface OpportunityDetailDto {
    Integer getOpportunityId();
    String getName();
    String getStage();
    BigDecimal getValue();
    String getCurrencyCode();
    LocalDate getExpectedCloseDate();
    Integer getCloseProbability();
    
    String getCompanyName();
    String getContactName();
    String getContactInfo();
    String getDescription();
    Integer getDaysInStage();
}