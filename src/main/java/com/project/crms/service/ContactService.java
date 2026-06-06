package com.project.crms.service;

import com.project.crms.model.Account;
import com.project.crms.model.Contact;
import com.project.crms.repositories.AccountRepository;
import com.project.crms.repositories.ContactRepository;
import com.project.crms.exception.ValidationUtils;
import com.project.crms.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@Service
public class ContactService {
    private static final Logger logger = LoggerFactory.getLogger(ContactService.class);
    
    @Autowired private ContactRepository contactRepository;
    @Autowired private AccountRepository accountRepository;

    /**
     * Adds a new contact to an account with comprehensive validation
     */
    public Contact addContact(Integer accountId, Contact contact) {
        logger.info("Adding new contact for account ID: {}", accountId);
        
        // Validate account ID
        ValidationUtils.validatePositiveId(accountId, "accountId");
        
        // Validate contact object
        validateContact(contact);
        
        // Verify account exists
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> {
                    logger.error("Account not found with ID: {}", accountId);
                    return new ResourceNotFoundException("Account", "accountId", accountId);
                });
        
        contact.setAccount(account);
        Contact savedContact = contactRepository.save(contact);
        logger.info("Contact added successfully with ID: {}", savedContact.getContactId());
        return savedContact;
    }

    /**
     * Updates an existing contact with comprehensive validation
     */
    public Contact updateContact(Integer contactId, Contact details) {
        logger.info("Updating contact ID: {}", contactId);
        
        // Validate contact ID
        ValidationUtils.validatePositiveId(contactId, "contactId");
        
        // Validate contact details
        validateContact(details);
        
        // Verify contact exists
        Contact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> {
                    logger.error("Contact not found with ID: {}", contactId);
                    return new ResourceNotFoundException("Contact", "contactId", contactId);
                });
        
        // Update fields
        contact.setContactName(details.getContactName());
        contact.setEmail(details.getEmail());
        contact.setPhone(details.getPhone());
        contact.setRole(details.getRole());
        contact.setVerticalIndustry(details.getVerticalIndustry());
        contact.setHqLocation(details.getHqLocation());
        contact.setStatus(details.getStatus());
        
        Contact updatedContact = contactRepository.save(contact);
        logger.info("Contact updated successfully with ID: {}", contactId);
        return updatedContact;
    }

    /**
     * Retrieves contact details by ID
     */
    public Contact getContactDetails(Integer contactId) {
        logger.info("Retrieving contact details for ID: {}", contactId);
        
        // Validate contact ID
        ValidationUtils.validatePositiveId(contactId, "contactId");
        
        return contactRepository.findById(contactId)
                .orElseThrow(() -> {
                    logger.error("Contact not found with ID: {}", contactId);
                    return new ResourceNotFoundException("Contact", "contactId", contactId);
                });
    }

    /**
     * Lists all contacts for a specific account
     */
    public List<Contact> listContactsByAccount(Integer accountId) {
        logger.info("Listing contacts for account ID: {}", accountId);
        
        // Validate account ID
        ValidationUtils.validatePositiveId(accountId, "accountId");
        
        // Verify account exists
        if (!accountRepository.existsById(accountId)) {
            logger.error("Account not found with ID: {}", accountId);
            throw new ResourceNotFoundException("Account", "accountId", accountId);
        }
        
        List<Contact> contacts = contactRepository.findByAccount_AccountId(accountId);
        logger.debug("Found {} contacts for account ID: {}", contacts.size(), accountId);
        return contacts;
    }

    /**
     * Internal validation method for Contact object
     */
    private void validateContact(Contact contact) {
        ValidationUtils.validateNotNull(contact, "contact");
        ValidationUtils.validateNotBlank(contact.getContactName(), "contactName");
        ValidationUtils.validateStringLength(contact.getContactName(), 2, 100, "contactName");
        ValidationUtils.validateEmail(contact.getEmail());
        ValidationUtils.validatePhone(contact.getPhone());
        ValidationUtils.validateNotBlank(contact.getRole(), "role");
        ValidationUtils.validateStringLength(contact.getRole(), 2, 50, "role");
        
        // Optional fields validation
        if (contact.getVerticalIndustry() != null && !contact.getVerticalIndustry().isBlank()) {
            ValidationUtils.validateStringLength(contact.getVerticalIndustry(), 2, 100, "verticalIndustry");
        }
        
        if (contact.getHqLocation() != null && !contact.getHqLocation().isBlank()) {
            ValidationUtils.validateStringLength(contact.getHqLocation(), 2, 100, "hqLocation");
        }
        
        if (contact.getStatus() != null) {
            ValidationUtils.validateEnum(contact.getStatus().toString(), Contact.ContactStatus.class, "status");
        }
    }
}