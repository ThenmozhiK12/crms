package com.project.crms.service;

import com.project.crms.model.*;
import com.project.crms.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

@Service
public class PipelineService {
    private static final Logger logger = LoggerFactory.getLogger(PipelineService.class);

    @Autowired private QuotationRepository quotationRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private AccountRepository accountRepository;
    @Autowired private LeadRepository leadRepository;
    @Autowired private ContactRepository contactRepository;
    @Autowired private OrderService orderService;
    @Autowired private UserRepository userRepository;

    @Transactional
    public void syncOpportunityStageOnQuoteSave(Integer oppId) {
        logger.info("Syncing opportunity stage on quote save for oppId={}", oppId);
        try {
            Opportunity opp = opportunityRepository.findById(oppId)
                    .orElseThrow(() -> new RuntimeException("Opportunity not found"));
            List<Quotation> existingQuotes = quotationRepository.findByOpportunityIdOrderByVersionNumberAsc(oppId);
            logger.debug("Found {} existing quotes for oppId={}", existingQuotes != null ? existingQuotes.size() : 0, oppId);
            if (existingQuotes == null || existingQuotes.size() <= 1) {
                opp.setStage("PROPOSAL");
                opp.setCloseProbability(50);
            } else {
                opp.setStage("NEGOTIATION");
                opp.setCloseProbability(70);
            }
            opportunityRepository.saveAndFlush(opp);
        } catch (Exception e) {
            logger.error("Error syncing opportunity stage for oppId={}: {}", oppId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public Quotation createQuotation(Integer oppId, Quotation quote) {
        logger.info("Creating quotation for oppId={}", oppId);
        logger.debug("Quotation details: {}", quote);
        try {
            Opportunity opp = opportunityRepository.findById(oppId)
                    .orElseThrow(() -> new RuntimeException("Opportunity not found"));
            if (quote.getSubtotal() == null) {
                quote.setSubtotal(opp.getValue());
            }
            quote.setOpportunityId(oppId);
            quote.setQuoteDate(LocalDateTime.now());
            quote.setStatus(Quotation.QuoteStatus.DRAFT);
            // Set currencyCode from Opportunity
            quote.setCurrencyCode(opp.getCurrencyCode());
            boolean hasExistingQuotes = quotationRepository.existsByOpportunityId(oppId);
            if (!hasExistingQuotes) {
                opp.setStage("PROPOSAL");
                opp.setCloseProbability(50);
            } else {
                opp.setStage("NEGOTIATION");
                opp.setCloseProbability(70);
            }
            opportunityRepository.saveAndFlush(opp);
            return quotationRepository.save(quote);
        } catch (Exception e) {
            logger.error("Error creating quotation for oppId={}: {}", oppId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public Quotation approveQuotation(Integer quoteId) {
        logger.info("Approving quotation with quoteId={}", quoteId);
        try {
            Quotation quote = quotationRepository.findById(quoteId)
                    .orElseThrow(() -> new RuntimeException("Quotation not found"));
            quote.setStatus(Quotation.QuoteStatus.APPROVED);
            quotationRepository.saveAndFlush(quote);

            // 1. Force Opportunity update directly to CLOSED_WON
            opportunityRepository.updateOpportunityStageRaw(quote.getOpportunityId(), "CLOSED_WON", 100);

            // 2. Locate Parent Lead info to fetch correct raw corporate name details
            Opportunity opp = opportunityRepository.findById(quote.getOpportunityId()).orElseThrow();
            Lead lead = leadRepository.findById(opp.getLeadId()).orElseThrow();

            Account finalAccount;
            
            // 3. Duplicate Prevention Check: Has this company purchased before?
            Optional<Account> existingAccountOpt = accountRepository.findByAccountName(lead.getCompanyName());
            
            if (existingAccountOpt.isPresent()) {
                finalAccount = existingAccountOpt.get();
                if (finalAccount.getStatus() == Account.AccountStatus.PROSPECT) {
                    finalAccount.setStatus(Account.AccountStatus.CUSTOMER);
                    finalAccount = accountRepository.save(finalAccount);
                }
                if (finalAccount.getCurrency() == null && opp.getCurrencyCode() != null) {
                    finalAccount.setCurrency(opp.getCurrencyCode());
                    finalAccount = accountRepository.save(finalAccount);
                }
                if (finalAccount.getBillingAdminId() == null && finalAccount.getCurrency() != null) {
                    autoAssignBillingAdmin(finalAccount);
                }
            } else {
                Account newAccount = new Account();
                newAccount.setOpportunityId(opp.getOpportunityId());
                newAccount.setAccountName(lead.getCompanyName());
                newAccount.setStatus(Account.AccountStatus.CUSTOMER);
                newAccount.setCurrency(opp.getCurrencyCode());
                // Assign account manager based on domain
                if (opp.getDomain() != null) {
                    User am = userRepository.findFirstByRoleAndDomain("ACCOUNT_MANAGER", opp.getDomain());
                    if (am != null) {
                        newAccount.setAccountManagerId(am.getId().intValue());
                    }
                }
                finalAccount = accountRepository.save(newAccount);
                autoAssignBillingAdmin(finalAccount);

                // Provision their first linked active business contact record
                Contact contact = new Contact();
                contact.setAccount(finalAccount);
                contact.setContactName(lead.getLeadName());
                
                String contactInfo = lead.getContactInfo();
                if (contactInfo != null && contactInfo.contains("@")) {
                    contact.setEmail(contactInfo);
                } else {
                    contact.setPhone(contactInfo);
                }
                contact.setStatus(Contact.ContactStatus.ACTIVE);
                contactRepository.save(contact);

                // Lock primary profile handle references
                finalAccount.setPrimaryContactId(contact.getContactId());
                finalAccount = accountRepository.save(finalAccount);
            }

            // 4. Instantly instantiate the downstream SalesOrder
            SalesOrder order = orderService.createOrderFromQuote(quoteId, finalAccount.getAccountId());
            logger.debug("Created order {} for approved quote {}", order.getOrderId(), quoteId);

            return quote;
        } catch (Exception e) {
            logger.error("Error approving quotation with quoteId={}: {}", quoteId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public Quotation rejectQuotation(Integer quoteId, String type) {
        logger.info("Rejecting quotation with quoteId={}, type={}", quoteId, type);
        try {
            Quotation quote = quotationRepository.findById(quoteId).orElseThrow();
            quote.setStatus(Quotation.QuoteStatus.REJECTED);

            opportunityRepository.updateOpportunityStageRaw(quote.getOpportunityId(), "CLOSED_LOST", 0);

            return quotationRepository.save(quote);
        } catch (Exception e) {
            logger.error("Error rejecting quotation with quoteId={}: {}", quoteId, e.getMessage(), e);
            throw e;
        }
    }

    public Map<String, Double> getPipelineSummary() {
        logger.info("Getting pipeline summary");
        Map<String, Double> summary = new HashMap<>();
        summary.put("PROSPECTING", 0.0);
        summary.put("PROPOSAL", 0.0);
        summary.put("NEGOTIATION", 0.0);
        summary.put("CLOSED_WON", 0.0);
        summary.put("CLOSED_LOST", 0.0);

        List<Opportunity> opportunities = opportunityRepository.findAll();
        logger.debug("Found {} opportunities", opportunities.size());

        for (Opportunity opp : opportunities) {
            String stage = opp.getStage();
            if (summary.containsKey(stage)) {
                double currentValue = summary.get(stage);
                double oppValue = (opp.getValue() != null) ? opp.getValue().doubleValue() : 0.0;
                summary.put(stage, currentValue + oppValue);
            }
        }

        return summary;
    }

    private void autoAssignBillingAdmin(Account account) {
        logger.info("Auto-assigning billing admin for accountId={}", account.getAccountId());
        if (account.getCurrency() == null) return;
        List<User> billingAdmins = userRepository.findByRoleAndCurrency("BILLING_ADMIN", account.getCurrency());
        if (!billingAdmins.isEmpty()) {
            User assignee = billingAdmins.stream()
                    .filter(u -> "ACTIVE".equals(u.getStatus()))
                    .findFirst()
                    .orElse(billingAdmins.get(0));
            account.setBillingAdminId(assignee.getId().intValue());
            accountRepository.save(account);
            logger.debug("Assigned billing admin {} to account {}", assignee.getId(), account.getAccountId());
        }
    }
}