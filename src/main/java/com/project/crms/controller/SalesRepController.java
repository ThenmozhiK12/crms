package com.project.crms.controller;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.core.io.ByteArrayResource;

import jakarta.mail.internet.MimeMessage;

import com.project.crms.model.User;
import com.project.crms.model.Lead;
import com.project.crms.model.Lead.LeadStatus;
import com.project.crms.model.Opportunity;
import com.project.crms.model.Quotation;
import com.project.crms.model.TaxConfig;
import com.project.crms.repositories.UserRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.dto.OpportunityDetailDto;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.TaxConfigRepository;
import com.project.crms.service.LeadService;
import com.project.crms.service.PipelineService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
@RequestMapping("/salesrep")
public class SalesRepController {
    private static final Logger logger = LoggerFactory.getLogger(SalesRepController.class);

    @Autowired private LeadService leadService;
    @Autowired private UserRepository userRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private PipelineService pipelineService;
    @Autowired private QuotationRepository quotationRepository;
    @Autowired private JavaMailSender mailSender;
    @Autowired private TaxConfigRepository taxConfigRepository;

    private static BigDecimal convertToINR(BigDecimal value, String currencyCode) {
        if (value == null) return BigDecimal.ZERO;
        if (currencyCode == null || "INR".equalsIgnoreCase(currencyCode)) return value;
        BigDecimal rate;
        switch (currencyCode.toUpperCase()) {
            case "USD": rate = new BigDecimal("83.5"); break;
            case "EUR": rate = new BigDecimal("91.0"); break;
            case "GBP": rate = new BigDecimal("106.0"); break;
            default: rate = BigDecimal.ONE;
        }
        return value.multiply(rate);
    }

    public static class ActiveQuotationCardWrapper {
        private OpportunityDetailDto opportunity;
        private List<Quotation> history;
        private String latestStatus;
        private BigDecimal latestTotal;

        public ActiveQuotationCardWrapper(OpportunityDetailDto opportunity, List<Quotation> history, String latestStatus, BigDecimal latestTotal) {
            this.opportunity = opportunity;
            this.history = history;
            this.latestStatus = latestStatus;
            this.latestTotal = latestTotal;
        }

        public OpportunityDetailDto getOpportunity() { return opportunity; }
        public List<Quotation> getHistory() { return history; }
        public String getLatestStatus() { return latestStatus; }
        public BigDecimal getLatestTotal() { return latestTotal; }
    }

    @GetMapping("/dashboard")
    public String showSalesRepDashboard(Model model, Principal principal) {
        logger.info("SalesRep '{}' accessed dashboard", principal.getName());
        logger.debug("Loading leads and opportunities for user '{}'.", principal.getName());
        User currentRep = userRepository.findByUsername(principal.getName());
        Integer repId = currentRep.getId().intValue();
        List<Lead> assignedLeads = leadService.getLeadsForSalesRep(repId);
        
        long assignedCount = assignedLeads.stream().filter(l -> l.getLeadStatus() == LeadStatus.ASSIGNED).count();
        long contactedCount = assignedLeads.stream().filter(l -> l.getLeadStatus() == LeadStatus.CONTACTED).count();
        long qualifiedCount = assignedLeads.stream().filter(l -> l.getLeadStatus() == LeadStatus.QUALIFIED).count();

        model.addAttribute("myLeads", assignedLeads);
        model.addAttribute("totalLeadsCount", assignedLeads.size());
        model.addAttribute("assignedLeadsCount", assignedCount);
        model.addAttribute("contactedCount", contactedCount);
        model.addAttribute("qualifiedCount", qualifiedCount);
        model.addAttribute("currentView", "leads");

        List<OpportunityDetailDto> myOpps = opportunityRepository.findBySalesRepId(repId);
        long activeOppsCount = myOpps.stream()
            .filter(o -> !"CLOSED_WON".equalsIgnoreCase(o.getStage()) && !"CLOSED_LOST".equalsIgnoreCase(o.getStage()))
            .count();
        long closedWonCount = myOpps.stream().filter(o -> "CLOSED_WON".equalsIgnoreCase(o.getStage())).count();
        
        BigDecimal totalPipelineValue = myOpps.stream()
            .filter(o -> !"CLOSED_WON".equalsIgnoreCase(o.getStage()) && !"CLOSED_LOST".equalsIgnoreCase(o.getStage()))
            .map(o -> convertToINR(o.getValue(), o.getCurrencyCode()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalClosed = myOpps.stream()
            .filter(o -> "CLOSED_WON".equalsIgnoreCase(o.getStage()) || "CLOSED_LOST".equalsIgnoreCase(o.getStage()))
            .count();
        double conversionRate = totalClosed > 0 ? (double) closedWonCount / totalClosed * 100 : 0.0;

        model.addAttribute("activeOppsCount", activeOppsCount);
        model.addAttribute("closedWonCount", closedWonCount);
        model.addAttribute("totalPipelineValue", totalPipelineValue);
        model.addAttribute("conversionRate", String.format("%.1f", conversionRate));

        return "salesrep/dashboard";
    }

    @PostMapping("/update-lead")
    public String updateLeadWorkflow(
            @RequestParam("leadId") Integer leadId,
            @RequestParam("status") String status,
            @RequestParam(value = "accountName", required = false) String accountName,
            @RequestParam(value = "value", required = false) BigDecimal value,
            @RequestParam(value = "currency", required = false) String currency,
            @RequestParam(value = "expectedCloseDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedCloseDate) {
        logger.info("Updating lead workflow for leadId={}, status={}", leadId, status);
        logger.debug("Params: accountName={}, value={}, currency={}, expectedCloseDate={}", accountName, value, currency, expectedCloseDate);
        
        Lead lead = leadService.getLeadById(leadId);
        if (lead != null) {
            if ("QUALIFIED".equalsIgnoreCase(status)) {
                String finalAccountName = (accountName != null && !accountName.trim().isEmpty()) 
                        ? accountName : (lead.getCompanyName() != null ? lead.getCompanyName() : lead.getLeadName());
                
                leadService.convertLeadToOpportunity(leadId, finalAccountName, value, expectedCloseDate, currency);
                return "redirect:/salesrep/opportunities"; 
            } else {
                if ("DNP".equalsIgnoreCase(status) || "CONTACTED".equalsIgnoreCase(status)) {
                    lead.setLeadStatus(LeadStatus.CONTACTED);
                } else if ("ASSIGNED".equalsIgnoreCase(status)) {
                    lead.setLeadStatus(LeadStatus.ASSIGNED);
                } else if ("LOST".equalsIgnoreCase(status)) {
                    lead.setLeadStatus(LeadStatus.LOST);
                }
                leadService.saveLead(lead);
            }
        }
        return "redirect:/salesrep/dashboard";
    }

    @GetMapping("/opportunities")
    public String showOpportunitiesHub(Model model, Principal principal) {
        logger.info("SalesRep '{}' accessed opportunities hub", principal.getName());
        User currentRep = userRepository.findByUsername(principal.getName());
        List<OpportunityDetailDto> allOpps = opportunityRepository.findBySalesRepId(currentRep.getId().intValue());
        
        BigDecimal totalPipelineValue = allOpps.stream()
                .filter(o -> o.getStage() != null && 
                        !"CLOSED_WON".equalsIgnoreCase(o.getStage()) && 
                        !"CLOSED_LOST".equalsIgnoreCase(o.getStage()))
                .map(o -> convertToINR(o.getValue(), o.getCurrencyCode()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
                
        long prospectingCount = allOpps.stream()
                .filter(o -> "PROSPECTING".equalsIgnoreCase(o.getStage())).count();
                
        long activeNegotiationsCount = allOpps.stream()
                .filter(o -> "PROPOSAL".equalsIgnoreCase(o.getStage()) || "NEGOTIATION".equalsIgnoreCase(o.getStage())).count();
                
        long closedWonCount = allOpps.stream()
                .filter(o -> "CLOSED_WON".equalsIgnoreCase(o.getStage())).count();
                
        long closedLostCount = allOpps.stream()
                .filter(o -> "CLOSED_LOST".equalsIgnoreCase(o.getStage())).count();

        long activeDealsCount = prospectingCount + activeNegotiationsCount;

        model.addAttribute("opportunities", allOpps);
        model.addAttribute("totalPipelineValue", totalPipelineValue);
        model.addAttribute("prospectingCount", prospectingCount);
        model.addAttribute("activeNegotiationsCount", activeNegotiationsCount);
        model.addAttribute("closedWonCount", closedWonCount);
        model.addAttribute("closedLostCount", closedLostCount);
        model.addAttribute("totalOppsCount", activeDealsCount);
        model.addAttribute("currentView", "opportunities");
        
        return "salesrep/opportunities";
    }

    @GetMapping("/create-quotation")
    public String displayQuotationWorkspace(@RequestParam("oppId") Integer oppId, Model model, Principal principal) {
        logger.info("SalesRep '{}' is creating quotation for oppId={}", principal.getName(), oppId);
        User currentRep = userRepository.findByUsername(principal.getName());
        List<OpportunityDetailDto> activeOpps = opportunityRepository.findBySalesRepId(currentRep.getId().intValue());
        
        OpportunityDetailDto dynamicTarget = activeOpps.stream()
                .filter(o -> o.getOpportunityId().equals(oppId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid Opportunity Context Reference"));

        Opportunity baseOpp = opportunityRepository.findById(oppId)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity Entity record missing"));

        long nextQuoteId = quotationRepository.findMaxQuotationId() + 1;
        int nextVersion = quotationRepository.findMaxVersionByOpportunityId(oppId) + 1;

        model.addAttribute("oppDetail", dynamicTarget);
        model.addAttribute("baseOpp", baseOpp);
        model.addAttribute("currentRep", currentRep);
        model.addAttribute("currentDate", LocalDate.now());
        model.addAttribute("defaultExpiryDate", LocalDate.now().plusDays(15));
        model.addAttribute("nextQuoteId", nextQuoteId);
        model.addAttribute("nextVersion", nextVersion);
        model.addAttribute("oppCurrency", baseOpp.getCurrencyCode() != null ? baseOpp.getCurrencyCode() : "INR");

        // TaxConfig for selected currency - fetch from DB, default to 0% if not found
        String currency = baseOpp.getCurrencyCode() != null ? baseOpp.getCurrencyCode() : "INR";
        TaxConfig taxConfig = taxConfigRepository.findByCurrency(currency).orElse(null);
        model.addAttribute("taxConfig", taxConfig);

        return "salesrep/create-quotation";
    }

    @PostMapping("/save-quotation")
    public String processQuotationCommit(
            @RequestParam("opportunityId") Integer opportunityId,
            @RequestParam("validUntil") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate validUntil,
            @RequestParam("subtotal") BigDecimal subtotal,
            @RequestParam("discount") BigDecimal discount,
            @RequestParam("tax") BigDecimal tax,
            RedirectAttributes redirectAttributes) {
        logger.info("Saving quotation for opportunityId={}", opportunityId);
        logger.debug("Quotation params: validUntil={}, subtotal={}, discount={}, tax={}", validUntil, subtotal, discount, tax);

        int currentMaxVersion = quotationRepository.findMaxVersionByOpportunityId(opportunityId);
        
        Quotation quote = new Quotation();
        quote.setOpportunityId(opportunityId);
        quote.setSubtotal(subtotal);
        quote.setDiscount(discount);
        quote.setTax(tax);
        quote.setValidUntil(validUntil);
        quote.setVersionNumber(currentMaxVersion + 1);
        quote.setQuoteDate(java.time.LocalDateTime.now());
        // Set currencyCode from Opportunity
        Opportunity opp = opportunityRepository.findById(opportunityId).orElse(null);
        if (opp != null) {
            quote.setCurrencyCode(opp.getCurrencyCode());
        }
        quote.setStatus(Quotation.QuoteStatus.PENDING_REVIEW);

        quotationRepository.save(quote);
        pipelineService.syncOpportunityStageOnQuoteSave(opportunityId);

        redirectAttributes.addFlashAttribute("successMsg", "Quote sent for review");
        return "redirect:/salesrep/quotations";
    }

    @PostMapping(value = "/quotation/send-with-pdf", consumes = {"multipart/form-data"})
    @ResponseBody 
    public ResponseEntity<?> createAndEmailQuotationPdf(
            @RequestParam("opportunityId") Integer opportunityId,
            @RequestParam("validUntil") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate validUntil,
            @RequestParam("subtotal") BigDecimal subtotal,
            @RequestParam("discount") BigDecimal discount,
            @RequestParam("tax") BigDecimal tax,
            @RequestParam("pdfFile") MultipartFile pdfFile,
            Principal principal) {
        logger.info("Sending quotation PDF to customer for opportunityId={}", opportunityId);
        logger.debug("PDF params: validUntil={}, subtotal={}, discount={}, tax={}, fileSize={}", validUntil, subtotal, discount, tax, pdfFile.getSize());
        Map<String, Object> response = new HashMap<>();
        try {
            User currentRep = userRepository.findByUsername(principal.getName());
            Opportunity baseOpp = opportunityRepository.findById(opportunityId)
                    .orElseThrow(() -> new IllegalArgumentException("Opportunity record missing"));
            
            List<OpportunityDetailDto> activeOpps = opportunityRepository.findBySalesRepId(currentRep.getId().intValue());
            OpportunityDetailDto dynamicTarget = activeOpps.stream()
                    .filter(o -> o.getOpportunityId().equals(opportunityId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Invalid Opportunity Context"));

            String clientEmail = dynamicTarget.getContactInfo();
            if (clientEmail == null || !clientEmail.contains("@")) {
                response.put("success", false);
                response.put("message", "Error: Client email is missing.");
                return ResponseEntity.badRequest().body(response);
            }

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setTo(clientEmail);
            helper.setSubject("Commercial Proposal Estimate - TechNova Solutions");
            helper.setText("Dear " + dynamicTarget.getContactName() + ",\n\nPlease find attached the official digital commercial estimate for your requested technical services proposal.\n\nBest Regards,\n" + currentRep.getFullName() + "\nTechNova Solutions");
            
            helper.addAttachment("Quotation_" + opportunityId + ".pdf", new ByteArrayResource(pdfFile.getBytes()));
            
            mailSender.send(message);

            // Save new quotation tracking layer directly with status 'SENT'
            int currentMaxVersion = quotationRepository.findMaxVersionByOpportunityId(opportunityId);
            Quotation quote = new Quotation();
            quote.setOpportunityId(opportunityId);
            quote.setSubtotal(subtotal);
            quote.setDiscount(discount);
            quote.setTax(tax);
            quote.setValidUntil(validUntil);
            quote.setVersionNumber(currentMaxVersion + 1);
            quote.setQuoteDate(java.time.LocalDateTime.now());
            // Set currencyCode from Opportunity
            if (baseOpp != null) {
                quote.setCurrencyCode(baseOpp.getCurrencyCode());
            }
            // CRITICAL FIX: Drops it straight into the External Customer Lifecycle!
            quote.setStatus(Quotation.QuoteStatus.SENT); 
            
            quotationRepository.save(quote);
            
            baseOpp.setStage("PROPOSAL");
            opportunityRepository.save(baseOpp);

            response.put("success", true);
            response.put("message", "Quote sent to customer");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Failed to send quotation PDF for opportunityId={}: {}", opportunityId, e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Attachment dispatch failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    
    }

    @GetMapping("/quotations")
    public String showQuotationManagementWorkspace(Model model, Principal principal) {
        User currentRep = userRepository.findByUsername(principal.getName());
        List<OpportunityDetailDto> activeOpps = opportunityRepository.findBySalesRepId(currentRep.getId().intValue());
        
        List<ActiveQuotationCardWrapper> activeCardsList = new ArrayList<>();

        for (OpportunityDetailDto opp : activeOpps) {
            List<Quotation> quoteHistory = quotationRepository.findByOpportunityIdOrderByVersionNumberAsc(opp.getOpportunityId());
            
            if (quoteHistory == null || quoteHistory.isEmpty()) {
                continue;
            }

            Quotation latestQuote = quoteHistory.get(quoteHistory.size() - 1);
            String currentStatus = latestQuote.getStatus().name();
            BigDecimal currentTotal = latestQuote.getTotal();

            activeCardsList.add(new ActiveQuotationCardWrapper(opp, quoteHistory, currentStatus, currentTotal));
        }

        model.addAttribute("activeCards", activeCardsList);
        model.addAttribute("currentView", "quotations");
        return "salesrep/manage-quotations";
    }

    @PostMapping("/quotation/send-to-customer")
    public String dispatchQuoteToExternalClient(@RequestParam("quotationId") Integer quotationId) {
        Quotation quote = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new IllegalArgumentException("Target quotation not found"));
        
        if (quote.getStatus() == Quotation.QuoteStatus.REVIEWED && quote.getManagerNotes() == null) {
            quote.setStatus(Quotation.QuoteStatus.SENT);
            quotationRepository.save(quote);
            Opportunity baseOpp = opportunityRepository.findById(quote.getOpportunityId()).orElse(null);
            if (baseOpp != null) {
                baseOpp.setStage("PROPOSAL");
                opportunityRepository.save(baseOpp);
            }
        }
        return "redirect:/salesrep/quotations";
    }

    @PostMapping("/quotation/update-status")
    public String updateQuotationStatusManual(@RequestParam("quotationId") Integer quotationId, 
                                              @RequestParam("status") String status) {
        if ("APPROVED".equalsIgnoreCase(status)) {
            pipelineService.approveQuotation(quotationId);
        } else if ("REJECTED".equalsIgnoreCase(status)) {
            pipelineService.rejectQuotation(quotationId, "FINAL");
        } else {
            Quotation quote = quotationRepository.findById(quotationId).orElseThrow();
            quote.setStatus(Quotation.QuoteStatus.valueOf(status));
            quotationRepository.save(quote);
            
            if ("SENT".equalsIgnoreCase(status)) {
                Opportunity baseOpp = opportunityRepository.findById(quote.getOpportunityId()).orElse(null);
                if (baseOpp != null) {
                    baseOpp.setStage("PROPOSAL");
                    opportunityRepository.save(baseOpp);
                }
            }
        }
        return "redirect:/salesrep/quotations";
    }

    @PostMapping("/quotation/log-customer-rejection")
    public String logCustomerRejectionManual(@RequestParam("quotationId") Integer quotationId, 
                                             @RequestParam("customerNotes") String customerNotes) {
        Quotation quote = quotationRepository.findById(quotationId).orElseThrow();
        quote.setCustomerNotes(customerNotes);
        quotationRepository.save(quote);
        
        pipelineService.rejectQuotation(quotationId, "FINAL"); 
        return "redirect:/salesrep/quotations";
    }

    @GetMapping("/create-quotation-revision")
    public String createQuotationRevision(@RequestParam("baseQuoteId") Integer baseQuoteId, Model model, Principal principal) {
        User currentRep = userRepository.findByUsername(principal.getName());
        
        Quotation baseQuote = quotationRepository.findById(baseQuoteId)
                .orElseThrow(() -> new IllegalArgumentException("Base quotation historical source missing"));
                
        List<OpportunityDetailDto> activeOpps = opportunityRepository.findBySalesRepId(currentRep.getId().intValue());
        
        OpportunityDetailDto dynamicTarget = activeOpps.stream()
                .filter(o -> o.getOpportunityId().equals(baseQuote.getOpportunityId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid Opportunity Context Reference"));

        Opportunity baseOpp = opportunityRepository.findById(baseQuote.getOpportunityId())
                .orElseThrow(() -> new IllegalArgumentException("Opportunity Entity record missing"));

        model.addAttribute("oppDetail", dynamicTarget);
        model.addAttribute("baseOpp", baseOpp);
        model.addAttribute("currentRep", currentRep);
        model.addAttribute("currentDate", LocalDate.now());
        model.addAttribute("defaultExpiryDate", baseQuote.getValidUntil());
        
        model.addAttribute("preFillSubtotal", baseQuote.getSubtotal());
        model.addAttribute("preFillDiscount", baseQuote.getDiscount());
        model.addAttribute("preFillTax", baseQuote.getTax());

        String revisionCurrency = baseOpp.getCurrencyCode() != null ? baseOpp.getCurrencyCode() : "INR";
        TaxConfig revisionTaxConfig = taxConfigRepository.findByCurrency(revisionCurrency).orElse(null);
        model.addAttribute("taxConfig", revisionTaxConfig);
        
        model.addAttribute("baseQuoteStatus", baseQuote.getStatus().toString());
        
        boolean isRevisionAfterRejection = (baseQuote.getStatus() == Quotation.QuoteStatus.REVIEWED && baseQuote.getManagerNotes() != null);
        model.addAttribute("isRevisionAfterRejection", isRevisionAfterRejection);
        
        return "salesrep/create-quotation";
    }
}
