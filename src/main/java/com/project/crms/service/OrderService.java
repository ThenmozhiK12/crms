package com.project.crms.service;

import com.project.crms.model.SalesOrder;
import com.project.crms.model.Invoice;
import com.project.crms.model.Quotation;
import com.project.crms.model.Opportunity;
import com.project.crms.model.User;
import com.project.crms.repositories.SalesOrderRepository;
import com.project.crms.repositories.InvoiceRepository;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.repositories.UserRepository;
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
public class OrderService {
    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    @Autowired private SalesOrderRepository salesOrderRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private QuotationRepository quotationRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private UserRepository userRepository;

    @Transactional
    public SalesOrder createOrderFromQuote(Integer quoteId, Integer accountId) {
        logger.info("Creating order from quoteId={}, accountId={}", quoteId, accountId);
        try {
            // Validate IDs
            ValidationUtils.validatePositiveId(quoteId, "quoteId");
            ValidationUtils.validatePositiveId(accountId, "accountId");
            
            Quotation quote = quotationRepository.findById(quoteId)
                    .orElseThrow(() -> {
                        logger.error("Quote not found with ID: {}", quoteId);
                        return new ResourceNotFoundException("Quotation", "quoteId", quoteId);
                    });
            
            logger.debug("Quote status: {}", quote.getStatus());
            if (quote.getStatus() != Quotation.QuoteStatus.APPROVED) {
                logger.error("Order cannot be created. Quotation {} is not APPROVED.", quoteId);
                throw new IllegalStateException("Order cannot be created. Quotation is not APPROVED.");
            }
            
            Opportunity opp = opportunityRepository.findById(quote.getOpportunityId())
                    .orElseThrow(() -> {
                        logger.error("Opportunity linked to quote not found");
                        return new ResourceNotFoundException("Opportunity", "opportunityId", quote.getOpportunityId());
                    });
            
            SalesOrder order = new SalesOrder();
            order.setQuotationId(quoteId);
            order.setAccountId(accountId);
            order.setOrderDate(LocalDate.now());
            order.setOrderTotal(quote.getTotal());
            order.setFulfillmentStatus(SalesOrder.FulfillmentStatus.PENDING);
            // Set currencyCode from Quotation
            order.setCurrencyCode(quote.getCurrencyCode());
            
            List<User> billingAdmins = userRepository.findByRole("BILLING_ADMIN");
            if (!billingAdmins.isEmpty()) {
                order.setAssignedTo(billingAdmins.get(0).getId().intValue());
                logger.debug("Assigned billing admin {} to order", billingAdmins.get(0).getId());
            }
            
            opp.setStage("CLOSED_WON");
            opp.setCloseProbability(100);
            opportunityRepository.save(opp);
            SalesOrder savedOrder = salesOrderRepository.save(order);
            logger.info("Order {} created successfully from quote {}", savedOrder.getOrderId(), quoteId);
            return savedOrder;
        } catch (Exception e) {
            logger.error("Error creating order from quoteId={}: {}", quoteId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public SalesOrder updateOrderStatus(Integer orderId, String status) {
        logger.info("Updating order status for orderId={}, status={}", orderId, status);
        try {
            // Validate parameters
            ValidationUtils.validatePositiveId(orderId, "orderId");
            ValidationUtils.validateNotBlank(status, "status");
            ValidationUtils.validateEnum(status, SalesOrder.FulfillmentStatus.class, "status");
            
            SalesOrder order = salesOrderRepository.findById(orderId)
                    .orElseThrow(() -> {
                        logger.error("Order not found with ID: {}", orderId);
                        return new ResourceNotFoundException("SalesOrder", "orderId", orderId);
                    });
            
            order.setFulfillmentStatus(SalesOrder.FulfillmentStatus.valueOf(status.toUpperCase()));
            SalesOrder updatedOrder = salesOrderRepository.save(order);
            logger.info("Order {} status updated to {}", orderId, status);
            return updatedOrder;
        } catch (Exception e) {
            logger.error("Error updating order status for orderId={}: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public Invoice generateInvoice(Integer orderId) {
        logger.info("Generating invoice for orderId={}", orderId);
        try {
            // Validate order ID
            ValidationUtils.validatePositiveId(orderId, "orderId");
            
            SalesOrder order = salesOrderRepository.findById(orderId)
                    .orElseThrow(() -> {
                        logger.error("Order not found with ID: {}", orderId);
                        return new ResourceNotFoundException("SalesOrder", "orderId", orderId);
                    });
            
            Invoice invoice = new Invoice();
            invoice.setOrderId(orderId);
            invoice.setInvoiceDate(LocalDate.now());
            invoice.setDueDate(LocalDate.now().plusDays(30));
            invoice.setAmountDue(order.getOrderTotal());
            invoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
            Invoice savedInvoice = invoiceRepository.save(invoice);
            logger.info("Invoice {} generated for order {}", savedInvoice.getInvoiceId(), orderId);
            return savedInvoice;
        } catch (Exception e) {
            logger.error("Error generating invoice for orderId={}: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public SalesOrder cancelOrder(Integer orderId) {
        logger.info("Cancelling order with orderId={}", orderId);
        try {
            // Validate order ID
            ValidationUtils.validatePositiveId(orderId, "orderId");
            
            SalesOrder order = salesOrderRepository.findById(orderId)
                    .orElseThrow(() -> {
                        logger.error("Order not found with ID: {}", orderId);
                        return new ResourceNotFoundException("SalesOrder", "orderId", orderId);
                    });
            
            if (order.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.SHIPPED || 
                order.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.COMPLETED) {
                logger.error("Cannot cancel order {} that has already been shipped or completed.", orderId);
                throw new IllegalStateException("Cannot cancel an order that has already been shipped or completed.");
            }
            
            order.setFulfillmentStatus(SalesOrder.FulfillmentStatus.CANCELLED);
            invoiceRepository.findByOrderId(orderId).ifPresent(invoice -> {
                invoice.setAmountDue(BigDecimal.ZERO);
                invoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
                invoiceRepository.save(invoice);
            });
            
            SalesOrder cancelledOrder = salesOrderRepository.save(order);
            logger.info("Order {} cancelled successfully", orderId);
            return cancelledOrder;
        } catch (Exception e) {
            logger.error("Error cancelling order with orderId={}: {}", orderId, e.getMessage(), e);
            throw e;
        }
    }

    public List<SalesOrder> getOrderHistory(Integer accountId) {
        logger.info("Fetching order history for accountId={}", accountId);
        
        // Validate account ID
        ValidationUtils.validatePositiveId(accountId, "accountId");
        
        List<SalesOrder> orders = salesOrderRepository.findByAccountId(accountId);
        logger.debug("Found {} orders for accountId={}", orders.size(), accountId);
        return orders;
    }
}