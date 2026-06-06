package com.project.crms.controller;

import com.project.crms.model.*;
import com.project.crms.service.PipelineService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/pipeline")
public class PipelineController {

    private static final Logger logger = LoggerFactory.getLogger(PipelineController.class);

    @Autowired private PipelineService pipelineService;

    @PostMapping("/quotation/create/{oppId}")
    public Quotation create(@PathVariable Integer oppId, @Valid @RequestBody Quotation quote) {
        logger.info("POST /api/pipeline/quotation/create/{} called", oppId);
        logger.debug("Quotation payload: {}", quote);
        try {
            Quotation result = pipelineService.createQuotation(oppId, quote);
            logger.info("Quotation created for oppId={}", oppId);
            return result;
        } catch (Exception e) {
            logger.error("Error creating quotation for oppId={}: {}", oppId, e.getMessage(), e);
            throw e;
        }
    }

    @PutMapping("/quotation/approve/{quoteId}")
    public Quotation approve(@PathVariable Integer quoteId) {
        logger.info("PUT /api/pipeline/quotation/approve/{} called", quoteId);
        try {
            Quotation result = pipelineService.approveQuotation(quoteId);
            logger.info("Quotation {} approved", quoteId);
            return result;
        } catch (Exception e) {
            logger.error("Error approving quotation {}: {}", quoteId, e.getMessage(), e);
            throw e;
        }
    }


    @GetMapping("/summary")
    public Map<String, Double> getSummary() {
        logger.info("GET /api/pipeline/summary called");
        try {
            Map<String, Double> summary = pipelineService.getPipelineSummary();
            logger.debug("Pipeline summary: {}", summary);
            return summary;
        } catch (Exception e) {
            logger.error("Error fetching pipeline summary: {}", e.getMessage(), e);
            throw e;
        }
    }
    
    @PutMapping("/quotation/reject/{quoteId}")
    public Quotation reject(@PathVariable Integer quoteId, @RequestParam(defaultValue = "RETRY") String type) {
        logger.info("PUT /api/pipeline/quotation/reject/{} called with type={}", quoteId, type);
        try {
            Quotation result = pipelineService.rejectQuotation(quoteId, type);
            logger.info("Quotation {} rejected with type {}", quoteId, type);
            return result;
        } catch (Exception e) {
            logger.error("Error rejecting quotation {}: {}", quoteId, e.getMessage(), e);
            throw e;
        }
    }
}