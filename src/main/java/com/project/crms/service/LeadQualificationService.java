package com.project.crms.service;

import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import com.project.crms.model.Lead;
import com.project.crms.model.User;
import com.project.crms.repositories.LeadRepository;
import com.project.crms.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class LeadQualificationService {
    private static final Logger logger = LoggerFactory.getLogger(LeadQualificationService.class);

    @Autowired 
    private LeadRepository leadRepository;

    @Autowired 
    private UserRepository userRepository;

    public void importLeadsFromCsv(MultipartFile file) throws Exception {
        logger.info("Importing leads from CSV file: {}", file.getOriginalFilename());
        try (Reader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
            CsvToBean<Lead> csvToBean = new CsvToBeanBuilder<Lead>(reader)
                    .withType(Lead.class)
                    .withIgnoreLeadingWhiteSpace(true)
                    .build();
            List<Lead> leads = csvToBean.parse();
            logger.debug("Parsed {} leads from CSV", leads.size());
            for (Lead lead : leads) {
                lead.setLeadStatus(Lead.LeadStatus.NEW); 
                leadRepository.save(lead);
            }
            logger.info("Imported {} leads from CSV", leads.size());
        } catch (Exception e) {
            logger.error("Error importing leads from CSV: {}", e.getMessage(), e);
            throw e;
        }
    }

    public Map<String, List<Lead>> getLeadsGroupedByDomain() {
        logger.info("Grouping leads by domain");
        List<Lead> newLeads = leadRepository.findByLeadStatus(Lead.LeadStatus.NEW);
        Map<String, List<Lead>> grouped = newLeads.stream()
                .collect(Collectors.groupingBy(Lead::getInterest));
        logger.debug("Grouped leads by domain: {} domains", grouped.size());
        return grouped;
    }

    @Transactional
    public void bulkSendToManager(List<Integer> selectedLeadIds, Integer managerId) {
        logger.info("Bulk sending leads to managerId={}", managerId);
        for (Integer id : selectedLeadIds) {
            leadRepository.findById(id).ifPresent(lead -> {
                lead.setAssignedTo(managerId);
                lead.setLeadStatus(Lead.LeadStatus.ROUTED);
                leadRepository.save(lead);
                logger.debug("Lead {} sent to manager {}", id, managerId);
            });
        }
    }

    public void confirmAndSend(Integer leadId) {
        logger.info("Confirming and sending lead {} to manager", leadId);
        try {
            Lead lead = leadRepository.findById(leadId)
                    .orElseThrow(() -> new RuntimeException("Lead not found"));
            lead.setLeadStatus(Lead.LeadStatus.ROUTED);
            leadRepository.save(lead);
            logger.info("Lead {} sent to manager", leadId);
        } catch (Exception e) {
            logger.error("Error sending lead {} to manager: {}", leadId, e.getMessage(), e);
            throw e;
        }
    }
}