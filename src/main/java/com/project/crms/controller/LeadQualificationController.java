package com.project.crms.controller;

import com.project.crms.repositories.UserRepository;
import com.project.crms.service.LeadQualificationService;
import com.project.crms.service.LeadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
@RequestMapping("/qa")
public class LeadQualificationController {
    private static final Logger logger = LoggerFactory.getLogger(LeadQualificationController.class);

    @Autowired 
    private LeadQualificationService qaService;

    @Autowired 
    private LeadService leadService;

    @Autowired 
    private UserRepository userRepository;

    @GetMapping("/dashboard")
    public String qaDashboard(@RequestParam(name = "view", defaultValue = "raw") String view, Model model) {
        logger.info("GET /qa/dashboard called with view={}", view);
        model.addAttribute("viewType", view);
        try {
            // Ensure leadService.getNewImportedLeads() performs: 
            // SELECT * FROM leadx WHERE leadStatus = 'NEW'
            model.addAttribute("newLeads", leadService.getNewImportedLeads());
            model.addAttribute("allManagers", userRepository.findByRole("SALES_MANAGER"));

            if ("grouped".equals(view)) {
                model.addAttribute("groupedLeads", qaService.getLeadsGroupedByDomain());
            }
            return "qa/dashboard";
        } catch (Exception e) {
            logger.error("Error loading QA dashboard: {}", e.getMessage(), e);
            return "error";
        }
    }

    @PostMapping("/import")
    public String uploadCsv(@RequestParam("file") MultipartFile file) throws Exception {
        logger.info("POST /qa/import called with file {}", file.getOriginalFilename());
        try {
            qaService.importLeadsFromCsv(file);
            logger.info("CSV import successful");
            return "redirect:/qa/dashboard?view=raw";
        } catch (Exception e) {
            logger.error("Error importing CSV: {}", e.getMessage(), e);
            throw e;
        }
    }

    @PostMapping("/bulk-send")
    public String bulkSend(@RequestParam(value = "selectedLeadIds", required = false) List<Integer> selectedLeadIds, 
                           @RequestParam Integer managerId) {
        logger.info("POST /qa/bulk-send called for manager {} with {} leads", managerId, selectedLeadIds != null ? selectedLeadIds.size() : 0);
        try {
            if (selectedLeadIds != null && !selectedLeadIds.isEmpty()) {
                qaService.bulkSendToManager(selectedLeadIds, managerId);
                logger.info("Bulk sent {} leads to manager {}", selectedLeadIds.size(), managerId);
            }
            return "redirect:/qa/dashboard?view=grouped";
        } catch (Exception e) {
            logger.error("Error in bulk send: {}", e.getMessage(), e);
            throw e;
        }
    }
}