package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonManagedReference;

@Entity
@Table(name = "Account")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "accountId")
    private Integer accountId;

    @Column(name = "opportunityId", nullable = false)
    @NotNull(message = "Opportunity ID is required")
    private Integer opportunityId; // Links to the approved deal context

    @Column(name = "accountName")
    @NotBlank(message = "Account name is required")
    @Size(min = 2, max = 150, message = "Account name must be between 2 and 150 characters")
    private String accountName;
    

    @Size(min = 2, max = 100, message = "Industry must be between 2 and 100 characters")
    private String industry;
    

    @Size(min = 5, max = 255, message = "Address must be between 5 and 255 characters")
    private String address;

    @Column(name = "primaryContactId")
    private Integer primaryContactId;

    @Column(name = "accountManagerId")
    private Integer accountManagerId;

    @Column(name = "billingAdminId")
    private Integer billingAdminId;

    //@NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
    private String currency; // INR, USD, EUR, GBP - derived from opportunity

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonManagedReference
    private List<Contact> contacts;

    public enum AccountStatus { PROSPECT, CUSTOMER, INACTIVE }

    // Getters and Setters
    public Integer getAccountId() { return accountId; }
    public void setAccountId(Integer accountId) { this.accountId = accountId; }
    
    public Integer getOpportunityId() { return opportunityId; }
    public void setOpportunityId(Integer opportunityId) { this.opportunityId = opportunityId; }

    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }
    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Integer getPrimaryContactId() { return primaryContactId; }
    public void setPrimaryContactId(Integer primaryContactId) { this.primaryContactId = primaryContactId; }
    public Integer getAccountManagerId() { return accountManagerId; }
    public void setAccountManagerId(Integer accountManagerId) { this.accountManagerId = accountManagerId; }
    public Integer getBillingAdminId() { return billingAdminId; }
    public void setBillingAdminId(Integer billingAdminId) { this.billingAdminId = billingAdminId; }
    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }
    public List<Contact> getContacts() { return contacts; }
    public void setContacts(List<Contact> contacts) { this.contacts = contacts; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
}