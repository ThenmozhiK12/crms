package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "Leadx")
public class Lead {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "leadId")
    private Integer leadId;

    private String source;
    
    @NotBlank(message = "Lead name is required")
    @Size(min = 2, max = 100, message = "Lead name must be between 2 and 100 characters")
    private String leadName; 
    
    @NotBlank(message = "Company name is required")
    @Size(min = 2, max = 150, message = "Company name must be between 2 and 150 characters")
    private String companyName;
    
    @Column(name = "contactInfo", columnDefinition = "TEXT")
    @NotBlank(message = "Contact information is required")
    @Size(min = 5, max = 500, message = "Contact info must be between 5 and 500 characters")
    private String contactInfo;

    @NotBlank(message = "Interest/Domain is required")
    @Size(min = 2, max = 100, message = "Interest must be between 2 and 100 characters")
    private String interest; 
    
    @Column(columnDefinition = "TEXT")
    private String description;


    private Integer assignedTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "leadStatus")
    private LeadStatus leadStatus;

    public enum LeadStatus { 
        NEW,              
        ROUTED,           
        ASSIGNED,         
        CONTACTED,         
        QUALIFIED,         
        LOST              
    }

    public Lead() {}

    public Integer getLeadId() { return leadId; }
    public void setLeadId(Integer leadId) { this.leadId = leadId; }

    public String getLeadName() { return leadName; }
    public void setLeadName(String leadName) { this.leadName = leadName; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public String getInterest() { return interest; }
    public void setInterest(String interest) { this.interest = interest; }


    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }

    public LeadStatus getLeadStatus() { return leadStatus; }
    public void setLeadStatus(LeadStatus leadStatus) { this.leadStatus = leadStatus; }
}