package com.project.crms.service;

import com.project.crms.model.Opportunity;
import com.project.crms.repositories.OpportunityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@Service
public class OpportunityService {
    private static final Logger logger = LoggerFactory.getLogger(OpportunityService.class);

    @Autowired 
    private OpportunityRepository opportunityRepository;

    // To update the stage (e.g., moving from PROSPECTING to NEGOTIATION)
    public Opportunity updateOpportunity(Integer id, Opportunity details) {
        logger.info("Updating opportunity with id={}", id);
        logger.debug("Update details: {}", details);
        try {
            Opportunity opp = opportunityRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Opportunity not found"));
            opp.setName(details.getName());
            opp.setValue(details.getValue());
            opp.setStage(details.getStage());
            opp.setCloseProbability(details.getCloseProbability());
            opp.setExpectedCloseDate(details.getExpectedCloseDate());
            Opportunity updated = opportunityRepository.save(opp);
            logger.info("Opportunity {} updated successfully", id);
            return updated;
        } catch (Exception e) {
            logger.error("Error updating opportunity with id={}: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    public Opportunity getOpportunityDetails(Integer id) {
        logger.info("Fetching opportunity details for id={}", id);
        Opportunity opp = opportunityRepository.findById(id).orElse(null);
        logger.debug("Fetched opportunity: {}", opp);
        return opp;
    }

    public List<Opportunity> getAllOpportunities() {
        logger.info("Fetching all opportunities");
        List<Opportunity> list = opportunityRepository.findAll();
        logger.debug("Found {} opportunities", list.size());
        return list;
    }
}