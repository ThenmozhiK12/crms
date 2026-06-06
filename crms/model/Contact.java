package com.project.crms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import com.fasterxml.jackson.annotation.JsonBackReference;

@Entity
@Table(name = "Contact")
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "contactId")
    private Integer contactId;

    // Ordered second using @JoinColumn mapping configuration
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accountId")
    @JsonBackReference
    private Account account;

    @Column(name = "contactName")
    @NotBlank(message = "Contact name is required")
    @Size(min = 2, max = 100, message = "Contact name must be between 2 and 100 characters")
    private String contactName;
   
//    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @Pattern(regexp = "^[\\d\\s\\-\\+\\(\\)]{7,20}$", message = "Phone number format is invalid")
    private String phone;

    @Size(min = 2, max = 50, message = "Role must be between 2 and 50 characters")
    private String role;

    @Size(min = 2, max = 100, message = "Vertical Industry must be between 2 and 100 characters")
    private String verticalIndustry;
    

    @Size(min = 2, max = 100, message = "HQ Location must be between 2 and 100 characters")
    private String hqLocation;

    @Enumerated(EnumType.STRING)
    private ContactStatus status;

    public enum ContactStatus { ACTIVE, INACTIVE }

    // Default Constructor
    public Contact() {}

    // Getters and Setters arranged in the exact same sequence
    public Integer getContactId() { return contactId; }
    public void setContactId(Integer contactId) { this.contactId = contactId; }

    public Account getAccount() { return account; }
    public void setAccount(Account account) { this.account = account; }

    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getVerticalIndustry() { return verticalIndustry; }
    public void setVerticalIndustry(String verticalIndustry) { this.verticalIndustry = verticalIndustry; }

    public String getHqLocation() { return hqLocation; }
    public void setHqLocation(String hqLocation) { this.hqLocation = hqLocation; }

    public ContactStatus getStatus() { return status; }
    public void setStatus(ContactStatus status) { this.status = status; }
}