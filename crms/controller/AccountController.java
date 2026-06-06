package com.project.crms.controller;

import com.project.crms.model.Account;
import com.project.crms.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private static final Logger logger = LoggerFactory.getLogger(AccountController.class);
    @Autowired private AccountService accountService;

    @PostMapping("/add")
    public Account addAccount(@Valid @RequestBody Account account) {
        logger.info("POST /api/accounts/add called");
        logger.debug("Account payload: {}", account);
        try {
            Account result = accountService.addAccount(account);
            logger.info("Account added with id {}", result.getAccountId());
            return result;
        } catch (Exception e) {
            logger.error("Error adding account: {}", e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/{id}")
    public Account getAccount(@PathVariable Integer id) {
        logger.info("GET /api/accounts/{} called", id);
        try {
            Account result = accountService.getAccount(id);
            logger.debug("Fetched account: {}", result);
            return result;
        } catch (Exception e) {
            logger.error("Error fetching account {}: {}", id, e.getMessage(), e);
            throw e;
        }
    }
    
    @DeleteMapping("/delete/{id}")
    public String deleteAccount(@PathVariable Integer id) {
        logger.info("DELETE /api/accounts/delete/{} called", id);
        try {
            accountService.deleteAccount(id);
            logger.info("Account {} deleted", id);
            return "Account #" + id + " and all associated contacts have been deleted.";
        } catch (Exception e) {
            logger.error("Error deleting account {}: {}", id, e.getMessage(), e);
            throw e;
        }
    }
    
    @PutMapping("/{accountId}/primary/{contactId}")
    public Account setPrimaryContact(@PathVariable Integer accountId, @PathVariable Integer contactId) {
        logger.info("PUT /api/accounts/{}/primary/{} called", accountId, contactId);
        try {
            Account result = accountService.setPrimaryContact(accountId, contactId);
            logger.info("Set primary contact {} for account {}", contactId, accountId);
            return result;
        } catch (Exception e) {
            logger.error("Error setting primary contact for account {}: {}", accountId, e.getMessage(), e);
            throw e;
        }
    }
}