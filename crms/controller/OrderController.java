package com.project.crms.controller;

import com.project.crms.model.SalesOrder;
import com.project.crms.model.Invoice;
import com.project.crms.model.Quotation;
import com.project.crms.model.Opportunity;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.service.OrderService;
import com.project.crms.exception.ValidationUtils;
import com.project.crms.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);

    @Autowired private OrderService orderService;
    @Autowired private QuotationRepository quotationRepository;
    @Autowired private OpportunityRepository opportunityRepository;

    @PostMapping("/create/{quoteId}")
    public SalesOrder createOrderFromQuote(@PathVariable Integer quoteId) {
        logger.info("POST /api/orders/create/{} called", quoteId);
        try {
            // Validate quote ID
            ValidationUtils.validatePositiveId(quoteId, "quoteId");
            
            Quotation quote = quotationRepository.findById(quoteId)
                    .orElseThrow(() -> {
                        logger.error("Quotation not found with ID: {}", quoteId);
                        return new ResourceNotFoundException("Quotation", "quoteId", quoteId);
                    });
            
            Opportunity opp = opportunityRepository.findById(quote.getOpportunityId())
                    .orElseThrow(() -> {
                        logger.error("Opportunity not found for quote {}", quoteId);
                        return new ResourceNotFoundException("Opportunity", "opportunityId", quote.getOpportunityId());
                    });
            
            logger.debug("Creating order for quote {} and assignedTo {}", quoteId, opp.getAssignedTo());
            return orderService.createOrderFromQuote(quoteId, opp.getAssignedTo());
        } catch (Exception e) {
            logger.error("Error creating order from quote {}: {}", quoteId, e.getMessage(), e);
            throw e;
        }
    }

    @PutMapping("/update-status/{orderId}")
    public SalesOrder updateOrderStatus(@PathVariable Integer orderId, @RequestParam String status) {
        logger.info("PUT /api/orders/update-status/{} called with status {}", orderId, status);
        try {
            // Validate parameters
            ValidationUtils.validatePositiveId(orderId, "orderId");
            ValidationUtils.validateNotBlank(status, "status");
            
            return orderService.updateOrderStatus(orderId, status);
        } catch (Exception e) {
            logger.error("Error updating order status for order {}: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }

    @PostMapping("/generate-invoice/{orderId}")
    public Invoice generateInvoice(@PathVariable Integer orderId) {
        logger.info("POST /api/orders/generate-invoice/{} called", orderId);
        try {
            // Validate order ID
            ValidationUtils.validatePositiveId(orderId, "orderId");
            
            return orderService.generateInvoice(orderId);
        } catch (Exception e) {
            logger.error("Error generating invoice for order {}: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/history/{accountId}")
    public List<SalesOrder> getOrderHistory(@PathVariable Integer accountId) {
        logger.info("GET /api/orders/history/{} called", accountId);
        try {
            // Validate account ID
            ValidationUtils.validatePositiveId(accountId, "accountId");
            
            List<SalesOrder> orders = orderService.getOrderHistory(accountId);
            logger.debug("Order history for account {}: {} orders", accountId, orders.size());
            return orders;
        } catch (Exception e) {
            logger.error("Error fetching order history for account {}: {}", accountId, e.getMessage(), e);
            throw e;
        }
    }
    
    @PutMapping("/cancel/{orderId}")
    public SalesOrder cancelOrder(@PathVariable Integer orderId) {
        logger.info("PUT /api/orders/cancel/{} called", orderId);
        try {
            // Validate order ID
            ValidationUtils.validatePositiveId(orderId, "orderId");
            
            return orderService.cancelOrder(orderId);
        } catch (Exception e) {
            logger.error("Error cancelling order {}: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }
}