package com.project.crms.controller;

import com.project.crms.dto.SalesOrderCardDto;
import com.project.crms.model.Account;
import com.project.crms.model.Invoice;
import com.project.crms.model.Opportunity;
import com.project.crms.model.PaymentLog;
import com.project.crms.model.Quotation;
import com.project.crms.model.SalesOrder;
import com.project.crms.model.User;
import com.project.crms.repositories.AccountRepository;
import com.project.crms.repositories.InvoiceRepository;
import com.project.crms.repositories.PaymentLogRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.SalesOrderRepository;
import com.project.crms.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.project.crms.model.Contact;
import com.project.crms.repositories.ContactRepository;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import jakarta.mail.internet.MimeMessage;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
@RequestMapping("/billing")
public class BillingAdminController {
    private static final Logger logger = LoggerFactory.getLogger(BillingAdminController.class);

    @Autowired
    private SalesOrderRepository salesOrderRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private QuotationRepository quotationRepository;

    @Autowired
    private OpportunityRepository opportunityRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private PaymentLogRepository paymentLogRepository;

    @Autowired
    private JavaMailSender mailSender;

    private Integer getBillingAdminId(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName());
        return user.getId().intValue();
    }

    private String getCurrencyForUser(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName());
        return user.getCurrency() != null ? user.getCurrency() : "INR";
    }

    private List<SalesOrder> getMyOrders(Authentication auth) {
        Integer userId = getBillingAdminId(auth);
        String currency = getCurrencyForUser(auth);
        // Only show orders matching the billing admin's currency
        List<SalesOrder> orders = salesOrderRepository.findByCurrencyCode(currency);
        return orders;
    }

    private List<Invoice> getMyInvoices(Authentication auth) {
        List<SalesOrder> orders = getMyOrders(auth);
        if (orders.isEmpty()) return Collections.emptyList();
        List<Integer> orderIds = orders.stream().map(SalesOrder::getOrderId).collect(Collectors.toList());
        return invoiceRepository.findByOrderIdIn(orderIds);
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        logger.info("GET /api/billing-admin/dashboard called");
        String currency = getCurrencyForUser(auth);

        List<SalesOrder> allOrders = getMyOrders(auth);
        List<Invoice> allInvoices = getMyInvoices(auth);

        long totalOrders = allOrders.size();
        long paidInvoices = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() == Invoice.PaymentStatus.PAID).count();
        long pendingInvoices = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() == Invoice.PaymentStatus.UNPAID).count();
        long overdueInvoices = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() == Invoice.PaymentStatus.OVERDUE).count();

        long awaitingInvoices = allOrders.stream()
                .filter(o -> allInvoices.stream().noneMatch(i -> i.getOrderId().equals(o.getOrderId())))
                .count();

        BigDecimal totalRevenue = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() == Invoice.PaymentStatus.PAID)
                .map(Invoice::getAmountDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutstanding = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() != Invoice.PaymentStatus.PAID)
                .map(i -> i.getAmountDue().subtract(i.getAmountPaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Average payment days
        long avgPaymentDays = 0;
        List<Invoice> paidList = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() == Invoice.PaymentStatus.PAID && i.getInvoiceDate() != null && i.getDueDate() != null)
                .collect(Collectors.toList());
        if (!paidList.isEmpty()) {
            long totalDays = paidList.stream()
                    .mapToLong(i -> java.time.temporal.ChronoUnit.DAYS.between(i.getInvoiceDate(), i.getDueDate()))
                    .sum();
            avgPaymentDays = totalDays / paidList.size();
        }

        // Actionable invoices: overdue or due within 7 days
        List<Invoice> actionableInvoices = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() != Invoice.PaymentStatus.PAID && i.getDueDate() != null)
                .filter(i -> java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), i.getDueDate()) <= 7)
                .sorted(Comparator.comparing(Invoice::getDueDate))
                .collect(Collectors.toList());

        long partiallyPaidCount = allInvoices.stream()
                .filter(i -> i.getPaymentStatus() == Invoice.PaymentStatus.PARTIALLY_PAID).count();

        model.addAttribute("paidCount", paidInvoices);
        model.addAttribute("pendingCount", pendingInvoices);
        model.addAttribute("overdueCount", overdueInvoices);
        model.addAttribute("awaitingCount", awaitingInvoices);
        model.addAttribute("partialCount", partiallyPaidCount);

        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalOutstanding", totalOutstanding);
        model.addAttribute("awaitingInvoices", awaitingInvoices);
        model.addAttribute("avgPaymentDays", avgPaymentDays);
        model.addAttribute("actionableInvoices", actionableInvoices);
        model.addAttribute("currency", currency);

        return "billing/dashboard";
    }

    @GetMapping("/sales-orders")
    public String salesOrders(Authentication auth, Model model) {
        logger.info("GET /api/billing-admin/sales-orders called");
        String currency = getCurrencyForUser(auth);
        List<SalesOrder> orders = getMyOrders(auth);
        List<Invoice> invoices = getMyInvoices(auth);

        Set<Integer> invoicedOrderIds = invoices.stream()
                .map(Invoice::getOrderId)
                .collect(Collectors.toSet());

        List<SalesOrderCardDto> orderCards = new ArrayList<>();
        for (SalesOrder order : orders) {
            SalesOrderCardDto card = new SalesOrderCardDto();
            card.setOrderId(order.getOrderId());
            card.setOrderDate(order.getOrderDate());
            card.setOrderTotal(order.getOrderTotal());
            card.setFulfillmentStatus(order.getFulfillmentStatus() != null ? order.getFulfillmentStatus().name() : "PENDING");
            card.setInvoiceGenerated(invoicedOrderIds.contains(order.getOrderId()));

            // Get company name from Account
            String companyName = "—";
            if (order.getAccountId() != null) {
                companyName = accountRepository.findById(order.getAccountId())
                        .map(Account::getAccountName).orElse("—");
            }
            card.setCompanyName(companyName);

            // Get service name from Opportunity via Quotation
            String serviceName = "—";
            if (order.getQuotationId() != null) {
                Quotation q = quotationRepository.findById(order.getQuotationId()).orElse(null);
                if (q != null && q.getOpportunityId() != null) {
                    serviceName = opportunityRepository.findById(q.getOpportunityId())
                            .map(Opportunity::getName).orElse("—");
                }
            }
            card.setServiceName(serviceName);

            // Payment info
            Optional<Invoice> inv = invoiceRepository.findByOrderId(order.getOrderId());
            if (inv.isPresent()) {
                card.setAmountPaid(inv.get().getAmountPaid());
                card.setPaymentStatus(inv.get().getPaymentStatus() != null ? inv.get().getPaymentStatus().name() : "UNPAID");
            }

            orderCards.add(card);
        }

        model.addAttribute("orderCards", orderCards);
        model.addAttribute("currency", currency);

        return "billing/sales-orders";
    }

    @GetMapping("/generate-invoice/{orderId}")
    public String showGenerateInvoiceForm(@PathVariable Integer orderId, Authentication auth, Model model) {
        logger.info("GET /api/billing-admin/generate-invoice/{} called", orderId);
        SalesOrder order = salesOrderRepository.findById(orderId).orElse(null);
        if (order == null) return "redirect:/billing/sales-orders";

        String companyName = "—";
        String serviceName = "—";
        String contactName = "—";
        String contactEmail = "";
        Integer accountId = order.getAccountId();

        if (accountId != null) {
            Account account = accountRepository.findById(accountId).orElse(null);
            if (account != null) {
                companyName = account.getAccountName();
                if (account.getPrimaryContactId() != null) {
                    Contact contact = contactRepository.findById(account.getPrimaryContactId()).orElse(null);
                    if (contact != null) {
                        contactName = contact.getContactName();
                        contactEmail = contact.getEmail() != null ? contact.getEmail() : (contact.getPhone() != null ? contact.getPhone() : "");
                    }
                }
                if (contactName.equals("—")) {
                    List<Contact> contacts = contactRepository.findByAccount_AccountId(accountId);
                    if (!contacts.isEmpty()) {
                        contactName = contacts.get(0).getContactName();
                        contactEmail = contacts.get(0).getEmail() != null ? contacts.get(0).getEmail() : (contacts.get(0).getPhone() != null ? contacts.get(0).getPhone() : "");
                    }
                }
            }
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal grandTotal = order.getOrderTotal() != null ? order.getOrderTotal() : BigDecimal.ZERO;

        if (order.getQuotationId() != null) {
            Quotation q = quotationRepository.findById(order.getQuotationId()).orElse(null);
            if (q != null) {
                subtotal = q.getSubtotal() != null ? q.getSubtotal() : BigDecimal.ZERO;
                discount = q.getDiscount() != null ? q.getDiscount() : BigDecimal.ZERO;
                tax = q.getTax() != null ? q.getTax() : BigDecimal.ZERO;
                grandTotal = q.getTotal() != null ? q.getTotal() : grandTotal;
                if (q.getOpportunityId() != null) {
                    serviceName = opportunityRepository.findById(q.getOpportunityId())
                            .map(Opportunity::getName).orElse("—");
                }
            }
        }

        model.addAttribute("order", order);
        model.addAttribute("companyName", companyName);
        model.addAttribute("serviceName", serviceName);
        model.addAttribute("contactName", contactName);
        model.addAttribute("contactEmail", contactEmail);
        model.addAttribute("customerId", "TNS-CUS-" + (accountId != null ? accountId : order.getOrderId()));
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("discount", discount);
        model.addAttribute("tax", tax);
        model.addAttribute("grandTotal", grandTotal);
        model.addAttribute("currency", getCurrencyForUser(auth));
        model.addAttribute("todayDate", LocalDate.now());
        model.addAttribute("dueDate", LocalDate.now().plusDays(30));

        User currentUser = userRepository.findByUsername(auth.getName());
        model.addAttribute("currentRep", currentUser);

        return "billing/generate-invoice";
    }

    @PostMapping("/generate-invoice")
    public String generateInvoice(@RequestParam Integer orderId,
                                  @RequestParam String invoiceDate,
                                  @RequestParam String dueDate,
                                  @RequestParam BigDecimal amountDue,
                                  @RequestParam(required = false) String paymentTerms,
                                  @RequestParam(required = false) String notes,
                                  Authentication auth,
                                  RedirectAttributes redirectAttributes) {
        logger.info("POST /api/billing-admin/generate-invoice called for orderId={}", orderId);
        Optional<Invoice> existing = invoiceRepository.findByOrderId(orderId);
        boolean sent = false;
        if (existing.isEmpty()) {
            SalesOrder order = salesOrderRepository.findById(orderId).orElse(null);
            if (order != null) {
                Invoice invoice = new Invoice();
                invoice.setOrderId(orderId);
                invoice.setInvoiceDate(LocalDate.parse(invoiceDate));
                invoice.setDueDate(LocalDate.parse(dueDate));
                invoice.setAmountDue(amountDue);
                invoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
                invoiceRepository.save(invoice);

                // Send email to customer
                try {
                    String customerEmail = null;
                    if (order.getAccountId() != null) {
                        Account account = accountRepository.findById(order.getAccountId()).orElse(null);
                        if (account != null) {
                            List<Contact> contacts = contactRepository.findByAccount_AccountId(account.getAccountId());
                            if (account.getPrimaryContactId() != null) {
                                Contact pc = contactRepository.findById(account.getPrimaryContactId()).orElse(null);
                                if (pc != null) customerEmail = pc.getEmail();
                            }
                            if (customerEmail == null && !contacts.isEmpty()) {
                                customerEmail = contacts.get(0).getEmail();
                            }
                        }
                    }
                    if (customerEmail != null && customerEmail.contains("@")) {
                        MimeMessage message = mailSender.createMimeMessage();
                        MimeMessageHelper helper = new MimeMessageHelper(message, true);
                        helper.setTo(customerEmail);
                        helper.setSubject("Invoice INV-" + orderId + " from TechNova Solutions");
                        helper.setText("Dear Customer,\n\nPlease find your invoice INV-" + orderId + " for the amount of ₹" + amountDue.toPlainString() + ".\n\nDue Date: " + dueDate + "\n\nPlease process the payment at your earliest convenience.\n\nBest Regards,\nTechNova Solutions Pvt. Ltd.\nBilling Department");
                        mailSender.send(message);
                        sent = true;
                    }
                } catch (Exception e) {
                    // Log but don't fail the invoice generation
                    e.printStackTrace();
                }
            }
        }
        if (sent) {
            redirectAttributes.addFlashAttribute("successMsg", "Invoice sent to customer successfully.");
        } else {
            redirectAttributes.addFlashAttribute("successMsg", "Invoice generated successfully.");
        }
        return "redirect:/billing/sales-orders";
    }

    @GetMapping("/view-invoice/{orderId}")
    public String viewInvoice(@PathVariable Integer orderId, Authentication auth, Model model) {
        logger.info("GET /api/billing-admin/view-invoice/{} called", orderId);
        Invoice invoice = invoiceRepository.findByOrderId(orderId).orElse(null);
        if (invoice == null) return "redirect:/billing/sales-orders";

        SalesOrder order = salesOrderRepository.findById(orderId).orElse(null);
        String companyName = "—";
        String serviceName = "—";
        if (order != null && order.getAccountId() != null) {
            companyName = accountRepository.findById(order.getAccountId())
                    .map(Account::getAccountName).orElse("—");
        }
        if (order != null && order.getQuotationId() != null) {
            Quotation q = quotationRepository.findById(order.getQuotationId()).orElse(null);
            if (q != null && q.getOpportunityId() != null) {
                serviceName = opportunityRepository.findById(q.getOpportunityId())
                        .map(Opportunity::getName).orElse("—");
            }
        }

        model.addAttribute("invoice", invoice);
        model.addAttribute("order", order);
        model.addAttribute("companyName", companyName);
        model.addAttribute("serviceName", serviceName);
        model.addAttribute("currency", getCurrencyForUser(auth));

        return "billing/view-invoice";
    }

    @GetMapping("/invoices")
    public String invoices(Authentication auth, Model model) {
        logger.info("GET /api/billing-admin/invoices called");
        String currency = getCurrencyForUser(auth);
        List<Invoice> allInvoices = getMyInvoices(auth);
        model.addAttribute("invoices", allInvoices);
        model.addAttribute("currency", currency);

        Map<Integer, List<PaymentLog>> logsMap = new HashMap<>();
        for (Invoice inv : allInvoices) {
            logsMap.put(inv.getInvoiceId(), paymentLogRepository.findByInvoiceIdOrderByPaymentDateDesc(inv.getInvoiceId()));
        }
        model.addAttribute("logsMap", logsMap);
        return "billing/invoices";
    }

    @PostMapping("/update-invoice-payment")
    public String updateInvoicePayment(@RequestParam Integer invoiceId,
                                       @RequestParam BigDecimal amountPaid,
                                       @RequestParam(required = false) String paymentStatus,
                                       RedirectAttributes redirectAttributes) {
        logger.info("POST /api/billing-admin/update-invoice-payment called for invoiceId={}", invoiceId);
        Invoice invoice = invoiceRepository.findById(invoiceId).orElse(null);
        if (invoice != null && amountPaid.compareTo(BigDecimal.ZERO) > 0) {
            // Log the payment
            PaymentLog log = new PaymentLog();
            log.setInvoiceId(invoiceId);
            log.setAmountPaid(amountPaid);
            log.setPaymentDate(java.time.LocalDateTime.now());
            log.setRemarks("Payment recorded");
            paymentLogRepository.save(log);

            // Calculate total paid from all logs
            List<PaymentLog> allLogs = paymentLogRepository.findByInvoiceIdOrderByPaymentDateDesc(invoiceId);
            BigDecimal totalPaid = allLogs.stream()
                    .map(PaymentLog::getAmountPaid)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            invoice.setAmountPaid(totalPaid);

            // Auto-determine status
            BigDecimal due = invoice.getAmountDue();
            if (totalPaid.compareTo(due) >= 0) {
                invoice.setPaymentStatus(Invoice.PaymentStatus.PAID);
            } else if (totalPaid.compareTo(BigDecimal.ZERO) > 0) {
                invoice.setPaymentStatus(Invoice.PaymentStatus.PARTIALLY_PAID);
            } else {
                invoice.setPaymentStatus(Invoice.PaymentStatus.UNPAID);
            }
            invoiceRepository.save(invoice);
            redirectAttributes.addFlashAttribute("successMsg", "₹" + amountPaid.toPlainString() + " payment recorded for INV-" + invoiceId);
        }
        return "redirect:/billing/invoices";
    }

    @GetMapping("/payment-history/{invoiceId}")
    public String paymentHistory(@PathVariable Integer invoiceId, Model model) {
        logger.info("GET /api/billing-admin/payment-history/{} called", invoiceId);
        Invoice invoice = invoiceRepository.findById(invoiceId).orElse(null);
        List<PaymentLog> logs = paymentLogRepository.findByInvoiceIdOrderByPaymentDateDesc(invoiceId);
        model.addAttribute("invoice", invoice);
        model.addAttribute("logs", logs);
        model.addAttribute("invoiceId", invoiceId);
        return "billing/payment-history";
    }
}
