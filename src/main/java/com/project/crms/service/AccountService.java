package com.project.crms.service;

import com.project.crms.model.Account;
import com.project.crms.repositories.AccountRepository;
import com.project.crms.exception.ValidationUtils;
import com.project.crms.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AccountService {
    private static final Logger logger = LoggerFactory.getLogger(AccountService.class);
    
    @Autowired private AccountRepository accountRepository;

    /**
     * Adds a new account with comprehensive validation
     */
    public Account addAccount(Account account) {
        logger.info("Adding new account");
        
        // Validate account object
        validateAccount(account);
        
        Account savedAccount = accountRepository.save(account);
        logger.info("Account added successfully with ID: {}", savedAccount.getAccountId());
        return savedAccount;
    }

    /**
     * Retrieves an account by ID
     */
    public Account getAccount(Integer id) {
        logger.info("Retrieving account with ID: {}", id);
        
        // Validate ID
        ValidationUtils.validatePositiveId(id, "accountId");
        
        return accountRepository.findById(id)
                .orElseThrow(() -> {
                    logger.error("Account not found with ID: {}", id);
                    return new ResourceNotFoundException("Account", "accountId", id);
                });
    }

    /**
     * Deletes an account by ID
     */
    public void deleteAccount(Integer id) {
        logger.info("Deleting account with ID: {}", id);
        
        // Validate ID
        ValidationUtils.validatePositiveId(id, "accountId");
        
        // Verify account exists before deletion
        if (!accountRepository.existsById(id)) {
            logger.error("Account not found for deletion with ID: {}", id);
            throw new ResourceNotFoundException("Account", "accountId", id);
        }
        
        accountRepository.deleteById(id);
        logger.info("Account deleted successfully with ID: {}", id);
    }

    /**
     * Sets the primary contact for an account
     */
    public Account setPrimaryContact(Integer accountId, Integer contactId) {
        logger.info("Setting primary contact {} for account {}", contactId, accountId);
        
        // Validate IDs
        ValidationUtils.validatePositiveId(accountId, "accountId");
        ValidationUtils.validatePositiveId(contactId, "contactId");
        
        // Verify account exists
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> {
                    logger.error("Account not found with ID: {}", accountId);
                    return new ResourceNotFoundException("Account", "accountId", accountId);
                });
        
        account.setPrimaryContactId(contactId);
        Account updatedAccount = accountRepository.save(account);
        logger.info("Primary contact set successfully for account {}", accountId);
        return updatedAccount;
    }

    /**
     * Internal validation method for Account object
     */
    private void validateAccount(Account account) {
        ValidationUtils.validateNotNull(account, "account");
        ValidationUtils.validateNotBlank(account.getAccountName(), "accountName");
        ValidationUtils.validateStringLength(account.getAccountName(), 2, 150, "accountName");
        ValidationUtils.validateNotBlank(account.getIndustry(), "industry");
        ValidationUtils.validateStringLength(account.getIndustry(), 2, 100, "industry");
        ValidationUtils.validateNotBlank(account.getAddress(), "address");
        ValidationUtils.validateStringLength(account.getAddress(), 5, 255, "address");
        ValidationUtils.validateCurrency(account.getCurrency());
        ValidationUtils.validatePositiveId(account.getOpportunityId(), "opportunityId");
        
        if (account.getStatus() != null) {
            ValidationUtils.validateEnum(account.getStatus().toString(), Account.AccountStatus.class, "status");
        }
    }
}