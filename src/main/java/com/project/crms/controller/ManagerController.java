package com.project.crms.controller;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.project.crms.model.User;
import com.project.crms.model.Lead;
import com.project.crms.model.Lead.LeadStatus;
import com.project.crms.model.Opportunity;
import com.project.crms.model.Quotation;
import com.project.crms.dto.SalesRepPerformanceDto;
import com.project.crms.dto.QuoteApprovalDashboardDto;
import com.project.crms.repositories.UserRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.LeadRepository;
import com.project.crms.service.LeadService;
import com.project.crms.service.ManagerService;
import com.project.crms.exception.ManagerNotFoundException;
import com.project.crms.exception.InvalidReassignmentException;
import com.project.crms.exception.QuoteApprovalException;

@Controller
@RequestMapping("/manager")
public class ManagerController {

    private static final Logger logger = LoggerFactory.getLogger(ManagerController.class);

    @Autowired private ManagerService managerService;
    @Autowired private LeadService leadService;
    @Autowired private UserRepository userRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private QuotationRepository quotationRepository;
    @Autowired private LeadRepository leadRepository;
    
    @GetMapping("/dashboard")
    public String showManagerDashboard(Model model, Principal principal) {
        String username = principal.getName();
        logger.info("Manager '{}' accessed dashboard", username);
        User currentManager = userRepository.findByUsername(username);
        if (currentManager == null) {
            throw new ManagerNotFoundException("Manager not found with username: " + username, username);
        }

        Map<String, Object> dashboardMetrics = managerService.getDashboardMetrics(currentManager.getId());
        model.addAllAttributes(dashboardMetrics);

        List<Lead> unassigned = leadRepository.findByAssignedToAndLeadStatus(currentManager.getId().intValue(), LeadStatus.ROUTED);
        model.addAttribute("unassignedCount", unassigned.size());

        logger.debug("Loaded dashboard for manager {}", username);
        return "manager/dashboard"; 
    }
    
    @GetMapping("/lead-tracks")
    public String showLeadTracksPage(Model model, Principal principal) {
        User currentManager = userRepository.findByUsername(principal.getName());
        Integer managerIdInt = currentManager.getId().intValue();
        

        List<Lead> unassigned = leadRepository.findByAssignedToAndLeadStatus(managerIdInt, LeadStatus.ROUTED);
        model.addAttribute("unassignedLeads", unassigned);
        model.addAttribute("unassignedCount", unassigned.size()); 
        
        List<User> salesReps = managerService.getRepsByManager(currentManager.getId());
        model.addAttribute("salesReps", salesReps);
        
        Map<String, Object> trackData = managerService.getPipelineTrackDataForTeam(salesReps);
        model.addAttribute("allocatedLeads", trackData.get("allocatedList"));
        
        Map<Integer, String> repNameMap = salesReps.stream()
            .collect(Collectors.toMap(r -> r.getId().intValue(), User::getUsername, (v1, v2) -> v1));
        model.addAttribute("repNameMap", repNameMap);
        
        model.addAttribute("pendingQuotesCount", trackData.get("pendingQuotesCount"));
        
        return "manager/lead-tracks";
    }

    @PostMapping("/assign-lead")
    public String assignLeadManual(
            @RequestParam("leadId") Integer leadId,
            @RequestParam("repId") Integer repId,
            Principal principal) {
        
        Lead lead = leadService.getLeadById(leadId);
        if (lead != null) {

            lead.setAssignedTo(repId);
            lead.setLeadStatus(LeadStatus.ASSIGNED);
            leadService.saveLead(lead);
            
            User currentManager = userRepository.findByUsername(principal.getName());
            User rep = userRepository.findById(Long.valueOf(repId)).orElse(null);
            if (rep != null && rep.getManagerId() == null) {
                rep.setManagerId(currentManager.getId());
                userRepository.save(rep);
            }
        }
        return "redirect:/manager/lead-tracks";
    }

    @PostMapping("/reassign-pipeline-item")
    public String reassignPipelineItemManual(
            @RequestParam("leadId") Integer leadId,
            @RequestParam(value = "opportunityId", required = false) Integer opportunityId,
            @RequestParam("repId") Integer repId) {
        
        if (opportunityId != null) {
            Opportunity opp = opportunityRepository.findById(opportunityId).orElse(null);
            if (opp != null) {
                if ("CLOSED_WON".equalsIgnoreCase(opp.getStage()) || "CLOSED_LOST".equalsIgnoreCase(opp.getStage())) {
                    logger.warn("Cannot reassign opportunity {} with status {}", opportunityId, opp.getStage());
                    throw new InvalidReassignmentException(
                        "Cannot reassign closed opportunity", 
                        opportunityId, 
                        "Opportunity status is " + opp.getStage()
                    );
                }
                
                opp.setAssignedTo(repId);
                opportunityRepository.save(opp);

                Lead parentLead = leadService.getLeadById(opp.getLeadId());
                if (parentLead != null) {
                    parentLead.setAssignedTo(repId);
                    leadService.saveLead(parentLead);
                }
            }
        } else {
            Lead lead = leadService.getLeadById(leadId);
            if (lead != null) {
                lead.setAssignedTo(repId);
                lead.setLeadStatus(LeadStatus.ASSIGNED); 
                leadService.saveLead(lead);
            }
        }
        return "redirect:/manager/lead-tracks";
    }

    @PostMapping("/auto-assign")
    public String autoAssign(Principal principal) {
        User manager = userRepository.findByUsername(principal.getName());
 
        List<Lead> unassignedLeads = leadRepository.findByAssignedToAndLeadStatus(manager.getId().intValue(), LeadStatus.ROUTED);
        List<User> salesReps = managerService.getRepsByManager(manager.getId());
        
        if (!unassignedLeads.isEmpty() && !salesReps.isEmpty()) {
            int repIndex = 0;
            for (Lead lead : unassignedLeads) {
                User assignedRep = salesReps.get(repIndex);
           
                lead.setAssignedTo(assignedRep.getId().intValue());
                lead.setLeadStatus(LeadStatus.ASSIGNED);
                leadService.saveLead(lead);
                
                if (assignedRep.getManagerId() == null) {
                    assignedRep.setManagerId(manager.getId());
                    userRepository.save(assignedRep);
                }
                
                repIndex = (repIndex + 1) % salesReps.size();
            }
        }
        return "redirect:/manager/lead-tracks";
    }
    
    @GetMapping("/sales-team")
    public String showSalesTeamPage(Model model, Principal principal) {
        User currentManager = userRepository.findByUsername(principal.getName());
        Long managerId = currentManager.getId();

        List<SalesRepPerformanceDto> teamStats = managerService.getSalesTeamPerformanceMetrics(managerId);
        model.addAttribute("salesRepsPerformanceData", teamStats);
        
        List<Lead> unassigned = leadRepository.findByAssignedToAndLeadStatus(currentManager.getId().intValue(), LeadStatus.ROUTED);
        model.addAttribute("unassignedCount", unassigned.size());
        
        return "manager/sales-team"; 
    }

    @PostMapping("/reassign-opportunity")
    public String reassignOpportunity(@RequestParam("opportunityId") Integer opportunityId, 
                                      @RequestParam("newRepId") Integer newRepId) {
        logger.debug("Attempting to reassign opportunity {} to rep {}", opportunityId, newRepId);
        managerService.reassignOpportunity(opportunityId, newRepId);
        return "redirect:/manager/sales-team";
    }

    @GetMapping("/quote-approvals")
    public String showManagerApprovalsDashboard(Model model, Principal principal) {
        User currentManager = userRepository.findByUsername(principal.getName());
        List<User> managedReps = managerService.getRepsByManager(currentManager.getId());
        
        Map<String, List<QuoteApprovalDashboardDto>> quoteDataMap = managerService.getSortedQuotationsForTeam(managedReps);
        List<QuoteApprovalDashboardDto> pendingApprovals = quoteDataMap.get("pending");
        
        model.addAttribute("pendingApprovals", pendingApprovals);
        model.addAttribute("historicalLogs", quoteDataMap.get("historical"));
        
        List<Lead> unassigned = leadRepository.findByAssignedToAndLeadStatus(currentManager.getId().intValue(), LeadStatus.ROUTED);
        model.addAttribute("unassignedCount", unassigned.size());
        model.addAttribute("pendingQuotesCount", pendingApprovals.size());
        
        return "manager/quote-approvals";
    }

    @PostMapping("/quote-approvals/action")
    public String processManagerVerdict(
            @RequestParam("quotationId") Integer quotationId,
            @RequestParam("verdict") String verdict,
            @RequestParam(value = "managerNotes", required = false) String managerNotes) {
        
        Quotation quote = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new QuoteApprovalException("Quotation not found", quotationId));
        
        quote.setStatus(Quotation.QuoteStatus.REVIEWED);
        
        if ("REJECTED".equalsIgnoreCase(verdict)) {
            quote.setManagerNotes(managerNotes != null && !managerNotes.trim().isEmpty() ? managerNotes : "Strategy refinement required.");
        } else {
            quote.setManagerNotes(null);
        }
        
        quotationRepository.save(quote);
        logger.info("Quote verdict processed: quotationId={}, verdict={}", quotationId, verdict);
        return "redirect:/manager/quote-approvals";
    }
}