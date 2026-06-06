package com.project.crms.dto;
import com.project.crms.model.Quotation;

public class QuoteApprovalDashboardDto {
        private Quotation quotation;
        private OpportunityDetailDto details;
        private String submittedByRepName;

        public QuoteApprovalDashboardDto(Quotation quotation, OpportunityDetailDto details, String submittedByRepName) {
            this.quotation = quotation;
            this.details = details;
            this.submittedByRepName = submittedByRepName;
        }
        public Quotation getQuotation() { return quotation; }
        public OpportunityDetailDto getDetails() { return details; }
        public String getSubmittedByRepName() { return submittedByRepName; }
    }