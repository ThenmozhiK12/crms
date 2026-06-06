package com.project.crms.controller;

import com.project.crms.model.Contact;
import com.project.crms.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {
    private static final Logger logger = LoggerFactory.getLogger(ContactController.class);
    @Autowired private ContactService contactService;

    @PostMapping("/add/{accountId}")
    public Contact addContact(@PathVariable Integer accountId, @Valid @RequestBody Contact contact) {
        logger.info("POST /api/contacts/add/{} called", accountId);
        logger.debug("Contact payload: {}", contact);
        try {
            Contact result = contactService.addContact(accountId, contact);
            logger.info("Contact added for account {}", accountId);
            return result;
        } catch (Exception e) {
            logger.error("Error adding contact for account {}: {}", accountId, e.getMessage(), e);
            throw e;
        }
    }

    @PutMapping("/update/{contactId}")
    public Contact updateContact(@PathVariable Integer contactId, @Valid @RequestBody Contact contact) {
        logger.info("PUT /api/contacts/update/{} called", contactId);
        logger.debug("Contact update payload: {}", contact);
        try {
            Contact result = contactService.updateContact(contactId, contact);
            logger.info("Contact {} updated", contactId);
            return result;
        } catch (Exception e) {
            logger.error("Error updating contact {}: {}", contactId, e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/{contactId}")
    public Contact getContactDetails(@PathVariable Integer contactId) {
        logger.info("GET /api/contacts/{} called", contactId);
        try {
            Contact result = contactService.getContactDetails(contactId);
            logger.debug("Fetched contact: {}", result);
            return result;
        } catch (Exception e) {
            logger.error("Error fetching contact {}: {}", contactId, e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/account/{accountId}")
    public List<Contact> listContactsByAccount(@PathVariable Integer accountId) {
        logger.info("GET /api/contacts/account/{} called", accountId);
        try {
            List<Contact> result = contactService.listContactsByAccount(accountId);
            logger.debug("Fetched {} contacts for account {}", result.size(), accountId);
            return result;
        } catch (Exception e) {
            logger.error("Error fetching contacts for account {}: {}", accountId, e.getMessage(), e);
            throw e;
        }
    }
}