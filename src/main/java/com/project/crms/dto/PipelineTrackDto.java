package com.project.crms.dto;

public class PipelineTrackDto {
    private Integer leadId;
    private Integer opportunityId; 
    private String name;
    private String companyName;
    private Integer assignedTo;
    private String displayStatus; 
    private boolean reassignable;

    // Standard Getters and Setters
    public Integer getLeadId() { return leadId; }
    public void setLeadId(Integer leadId) { this.leadId = leadId; }
    public Integer getOpportunityId() { return opportunityId; }
    public void setOpportunityId(Integer opportunityId) { this.opportunityId = opportunityId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }
    public String getDisplayStatus() { return displayStatus; }
    public void setDisplayStatus(String displayStatus) { this.displayStatus = displayStatus; }
    public boolean isReassignable() { return reassignable; }
    public void setReassignable(boolean reassignable) { this.reassignable = reassignable; }
}