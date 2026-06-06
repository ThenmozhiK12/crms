package com.project.crms.service;

import com.project.crms.model.*;
import com.project.crms.repositories.LeadRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.exception.ValidationUtils;
import com.project.crms.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class LeadService {
    private static final Logger logger = LoggerFactory.getLogger(LeadService.class);
    @Autowired private LeadRepository leadRepository;
    @Autowired private OpportunityRepository opportunityRepository;

    public Lead captureLead(Lead lead) {
        logger.info("Capturing new lead: {}", lead);
        try {
            // Validate lead object
            validateLead(lead);
            
            lead.setLeadStatus(Lead.LeadStatus.NEW);
            Lead saved = leadRepository.save(lead);
            logger.info("Lead {} captured successfully", saved.getLeadId());
            return saved;
        } catch (Exception e) {
            logger.error("Error capturing lead: {}", e.getMessage(), e);
            throw e;
        }
    }

    public Lead qualifyLead(Integer leadId) {
        logger.info("Qualifying lead with id={}", leadId);
        try {
            // Validate lead ID
            ValidationUtils.validatePositiveId(leadId, "leadId");
            
            Lead lead = leadRepository.findById(leadId)
                    .orElseThrow(() -> {
                        logger.error("Lead not found with ID: {}", leadId);
                        return new ResourceNotFoundException("Lead", "leadId", leadId);
                    });
            
            lead.setLeadStatus(Lead.LeadStatus.QUALIFIED);
            Lead qualified = leadRepository.save(lead);
            logger.info("Lead {} qualified", leadId);
            return qualified;
        } catch (Exception e) {
            logger.error("Error qualifying lead {}: {}", leadId, e.getMessage(), e);
            throw e;
        }
    }

    public List<Lead> getLeadPipeline() {
        logger.info("Fetching all leads in pipeline");
        List<Lead> leads = leadRepository.findAll();
        logger.debug("Found {} leads in pipeline", leads.size());
        return leads;
    }
    
    public List<Lead> getUnassignedLeads() {
        logger.info("Fetching unassigned leads");
        List<Lead> leads = leadRepository.findAllByAssignedToIsNull();
        logger.debug("Found {} unassigned leads", leads.size());
        return leads;
    }
    
    public List<Lead> getNewImportedLeads() {
        logger.info("Fetching new imported leads");
        List<Lead> leads = leadRepository.findByLeadStatus(Lead.LeadStatus.NEW);
        logger.debug("Found {} new imported leads", leads.size());
        return leads;
    }

    public List<Lead> getLeadsForManager(Integer managerId) {
        logger.info("Fetching leads for managerId={}", managerId);
        
        // Validate manager ID
        ValidationUtils.validatePositiveId(managerId, "managerId");
        
        List<Lead> leads = leadRepository.findByAssignedToAndLeadStatus(managerId, Lead.LeadStatus.ROUTED);
        logger.debug("Found {} leads for manager {}", leads.size(), managerId);
        return leads;
    }
    
    public Lead markLeadAsLost(Integer id) {
        logger.info("Marking lead {} as lost", id);
        try {
            // Validate lead ID
            ValidationUtils.validatePositiveId(id, "leadId");
            
            Lead lead = leadRepository.findById(id)
                    .orElseThrow(() -> {
                        logger.error("Lead not found with ID: {}", id);
                        return new ResourceNotFoundException("Lead", "leadId", id);
                    });
            
            lead.setLeadStatus(Lead.LeadStatus.LOST);
            Lead lost = leadRepository.save(lead);
            logger.info("Lead {} marked as lost", id);
            return lost;
        } catch (Exception e) {
            logger.error("Error marking lead {} as lost: {}", id, e.getMessage(), e);
            throw e;
        }
    }
    
    public List<Lead> getLeadsForSalesRep(Integer repId) {
        logger.info("Fetching leads for sales rep id={}", repId);
        
        // Validate sales rep ID
        ValidationUtils.validatePositiveId(repId, "repId");
        
        List<Lead> leads = leadRepository.findByAssignedTo(repId);
        logger.debug("Found {} leads for sales rep {}", leads.size(), repId);
        return leads;
    }

    public Lead getLeadById(Integer leadId) {
        logger.info("Fetching lead by id={}", leadId);
        
        // Validate lead ID
        ValidationUtils.validatePositiveId(leadId, "leadId");
        
        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> {
                    logger.error("Lead not found with ID: {}", leadId);
                    return new ResourceNotFoundException("Lead", "leadId", leadId);
                });
        
        logger.debug("Fetched lead: {}", lead);
        return lead;
    }

    public Lead saveLead(Lead lead) {
        logger.info("Saving lead: {}", lead);
        
        // Validate lead object
        validateLead(lead);
        
        Lead saved = leadRepository.save(lead);
        logger.info("Lead {} saved", saved.getLeadId());
        return saved;
    }

    @Transactional
    public Opportunity convertLeadToOpportunity(Integer leadId, String accountName, BigDecimal estimatedValue, LocalDate closeDate, String currencyCode) {
        logger.info("Converting lead {} to opportunity", leadId);
        try {
            // Validate parameters
            ValidationUtils.validatePositiveId(leadId, "leadId");
            ValidationUtils.validateNotBlank(accountName, "accountName");
            ValidationUtils.validateCurrency(currencyCode != null ? currencyCode : "INR");
            
            Lead lead = leadRepository.findById(leadId)
                    .orElseThrow(() -> {
                        logger.error("Lead not found with ID: {}", leadId);
                        return new ResourceNotFoundException("Lead", "leadId", leadId);
                    });
            
            Opportunity opp = new Opportunity();
            opp.setLeadId(lead.getLeadId());
            opp.setAssignedTo(lead.getAssignedTo());
            opp.setName(accountName + " Deal");
            opp.setCurrencyCode(currencyCode != null ? currencyCode : "INR");
            opp.setValue(estimatedValue != null ? estimatedValue : BigDecimal.ZERO);
            opp.setStage("PROSPECTING"); 
            opp.setCloseProbability(10); 
            opp.setExpectedCloseDate(closeDate != null ? closeDate : LocalDate.now().plusMonths(1));
            // Map domain from lead.interest
            opp.setDomain(lead.getInterest());
            lead.setLeadStatus(Lead.LeadStatus.QUALIFIED);
            leadRepository.save(lead);
            Opportunity savedOpp = opportunityRepository.save(opp);
            logger.info("Lead {} converted to opportunity {}", leadId, savedOpp.getOpportunityId());
            return savedOpp;
        } catch (Exception e) {
            logger.error("Error converting lead {} to opportunity: {}", leadId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Internal validation method for Lead object
     */
    private void validateLead(Lead lead) {
        ValidationUtils.validateNotNull(lead, "lead");
        // Add more lead-specific validations as needed
    }
}