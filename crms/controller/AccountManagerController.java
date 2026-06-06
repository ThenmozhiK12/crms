package com.project.crms.controller;

import com.project.crms.model.User;
import com.project.crms.model.Contact;
import com.project.crms.model.Account;
import com.project.crms.model.SalesOrder;
import com.project.crms.model.Invoice;
import com.project.crms.model.PaymentLog;
import com.project.crms.repositories.UserRepository;
import com.project.crms.repositories.ContactRepository;
import com.project.crms.repositories.SalesOrderRepository;
import com.project.crms.repositories.InvoiceRepository;
import com.project.crms.repositories.PaymentLogRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/account")
public class AccountManagerController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired 
    private JpaRepository<Account, Integer> accountRepository;

    @Autowired
    private SalesOrderRepository salesOrderRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentLogRepository paymentLogRepository;

    // Helper to build primary contact map
    private Map<Integer, String> buildPrimaryContactMap(List<Account> accounts) {
        Map<Integer, String> map = new HashMap<>();
        for (Account acc : accounts) {
            if (acc.getPrimaryContactId() != null) {
                Optional<Contact> pc = contactRepository.findById(acc.getPrimaryContactId());
                map.put(acc.getAccountId(), pc.map(Contact::getContactName).orElse("--"));
            }
        }
        return map;
    }

    // ================================================================= -->
    // 1. DASHBOARD PORTFOLIO ROUTE VIEW                                 -->
    // ================================================================= -->
    @GetMapping("/dashboard")
    public String showAccountManagerDashboard(Authentication authentication, Model model) {
        String username = authentication.getName();
        User currentUser = userRepository.findByUsername(username);
        model.addAttribute("user", currentUser);

        List<Contact> liveContacts = contactRepository.findAll();
        List<Account> liveAccounts = accountRepository.findAll();
        List<SalesOrder> liveOrders = salesOrderRepository.findAll();
        List<Invoice> liveInvoices = invoiceRepository.findAll();

        model.addAttribute("contacts", liveContacts);
        model.addAttribute("contactsCount", liveContacts.size());
        model.addAttribute("accounts", liveAccounts);
        model.addAttribute("accountsCount", liveAccounts.size());
        model.addAttribute("primaryContactMap", buildPrimaryContactMap(liveAccounts));
        model.addAttribute("ordersCount", liveOrders.size());
        model.addAttribute("invoicesCount", liveInvoices.size());

        // Account status counts
        long customerCount = liveAccounts.stream().filter(a -> a.getStatus() == Account.AccountStatus.CUSTOMER).count();
        long prospectCount = liveAccounts.stream().filter(a -> a.getStatus() == Account.AccountStatus.PROSPECT).count();
        long inactiveCount = liveAccounts.stream().filter(a -> a.getStatus() == Account.AccountStatus.INACTIVE).count();
        model.addAttribute("customerCount", customerCount);
        model.addAttribute("prospectCount", prospectCount);
        model.addAttribute("inactiveCount", inactiveCount);

        // Fulfillment status counts
        long pendingOrders = liveOrders.stream().filter(o -> o.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.PENDING).count();
        long processingOrders = liveOrders.stream().filter(o -> o.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.PROCESSING).count();
        long shippedOrders = liveOrders.stream().filter(o -> o.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.SHIPPED).count();
        long completedOrders = liveOrders.stream().filter(o -> o.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.COMPLETED).count();
        long cancelledOrders = liveOrders.stream().filter(o -> o.getFulfillmentStatus() == SalesOrder.FulfillmentStatus.CANCELLED).count();
        model.addAttribute("pendingOrders", pendingOrders);
        model.addAttribute("processingOrders", processingOrders);
        model.addAttribute("shippedOrders", shippedOrders);
        model.addAttribute("completedOrders", completedOrders);
        model.addAttribute("cancelledOrders", cancelledOrders);

        // Contacts per account for bar chart
        Map<String, Integer> contactsPerAccount = new HashMap<>();
        for (Account acc : liveAccounts) {
            long count = liveContacts.stream().filter(c -> c.getAccount() != null && c.getAccount().getAccountId().equals(acc.getAccountId())).count();
            contactsPerAccount.put(acc.getAccountName() != null ? acc.getAccountName() : "ID:" + acc.getAccountId(), (int) count);
        }
        model.addAttribute("contactsPerAccount", contactsPerAccount);

        // Active vs Inactive contacts
        long activeContacts = liveContacts.stream().filter(c -> c.getStatus() == Contact.ContactStatus.ACTIVE).count();
        long inactiveContacts = liveContacts.stream().filter(c -> c.getStatus() == Contact.ContactStatus.INACTIVE).count();
        model.addAttribute("activeContacts", activeContacts);
        model.addAttribute("inactiveContacts", inactiveContacts);

        // Points to templates/account/dashboard_portfolio.html
        return "account/dashboard_portfolio"; 
    }

    // ================================================================= -->
    // 2. ACCOUNT WORKSPACE ROUTE VIEW                                   -->
    // ================================================================= -->
    @GetMapping("/workspace")
    public String showAccountWorkspace(Authentication authentication, Model model) {
        String username = authentication.getName();
        User currentUser = userRepository.findByUsername(username);
        model.addAttribute("user", currentUser);

        List<Contact> liveContacts = contactRepository.findAll();
        List<Account> liveAccounts = accountRepository.findAll();

        model.addAttribute("contacts", liveContacts);
        model.addAttribute("contactsCount", liveContacts.size());
        model.addAttribute("accounts", liveAccounts);
        model.addAttribute("accountsCount", liveAccounts.size());

        // Build map of accountId -> primaryContactId for JS usage
        Map<Integer, Integer> primaryContactIds = new HashMap<>();
        for (Account acc : liveAccounts) {
            if (acc.getPrimaryContactId() != null) {
                primaryContactIds.put(acc.getAccountId(), acc.getPrimaryContactId());
            }
        }
        model.addAttribute("primaryContactIds", primaryContactIds);

        // Points to templates/account/account_workspace.html
        return "account/account_workspace";
    }

    // ================================================================= -->
    // 3. POST ACTION: SAVE NEW CONTACT RECORD                           -->
    // ================================================================= -->
    @PostMapping("/add-contact")
    public String saveNewContactRecord(@RequestParam("contactName") String contactName,
                                       @RequestParam("email") String email,
                                       @RequestParam("phone") String phone,
                                       @RequestParam("accountId") Integer accountId,
                                       @RequestParam("role") String role,
                                       @RequestParam("status") String statusStr,
                                       @RequestParam(value = "verticalIndustry", required = false) String verticalIndustry,
                                       @RequestParam(value = "hqLocation", required = false) String hqLocation,
                                       RedirectAttributes redirectAttributes) {
        try {
            Contact contact = new Contact();
            contact.setContactName(contactName);
            contact.setEmail(email);
            contact.setPhone(phone);
            contact.setRole(role);
            contact.setVerticalIndustry(verticalIndustry);
            contact.setHqLocation(hqLocation);

            if ("ACTIVE".equalsIgnoreCase(statusStr)) {
                contact.setStatus(Contact.ContactStatus.ACTIVE);
            } else {
                contact.setStatus(Contact.ContactStatus.INACTIVE);
            }

            Optional<Account> targetAccountOpt = accountRepository.findById(accountId);
            if (targetAccountOpt.isPresent()) {
                contact.setAccount(targetAccountOpt.get());
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Error: Account ID " + accountId + " does not exist!");
                return "redirect:/account/workspace";
            }

            contactRepository.save(contact);
            redirectAttributes.addFlashAttribute("successMessage", "Contact record saved and linked successfully!");

        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "System Error: " + e.getMessage());
        }

        return "redirect:/account/workspace";
    }

    // ================================================================= -->
    // 4. POST ACTION: MODIFY EXISTING CONTACT PROPERTIES                -->
    // ================================================================= -->
    @PostMapping("/update-contact/{id}")
    public String updateContactRecord(@PathVariable("id") Integer contactId,
                                      @RequestParam("contactName") String contactName,
                                      @RequestParam("email") String email,
                                      @RequestParam("phone") String phone,
                                      @RequestParam("accountId") Integer accountId,
                                      @RequestParam("role") String role,
                                      @RequestParam("status") String statusStr,
                                      @RequestParam(value = "verticalIndustry", required = false) String verticalIndustry,
                                      @RequestParam(value = "hqLocation", required = false) String hqLocation,
                                      RedirectAttributes redirectAttributes) {
        try {
            Optional<Contact> existingContactOpt = contactRepository.findById(contactId);
            if (existingContactOpt.isPresent()) {
                Contact contact = existingContactOpt.get();
                contact.setContactName(contactName);
                contact.setEmail(email);
                contact.setPhone(phone);
                contact.setRole(role);
                contact.setVerticalIndustry(verticalIndustry);
                contact.setHqLocation(hqLocation);

                if ("ACTIVE".equalsIgnoreCase(statusStr)) {
                    contact.setStatus(Contact.ContactStatus.ACTIVE);
                } else {
                    contact.setStatus(Contact.ContactStatus.INACTIVE);
                }

                Optional<Account> targetAccountOpt = accountRepository.findById(accountId);
                if (targetAccountOpt.isPresent()) {
                    contact.setAccount(targetAccountOpt.get());
                }

                contactRepository.save(contact);
                redirectAttributes.addFlashAttribute("successMessage", "Contact properties modified successfully.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Error: Contact ID " + contactId + " not found.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "System Error: " + e.getMessage());
        }

        return "redirect:/account/workspace";
    }

    // ================================================================= -->
    // 5. POST ACTION: PERMANENTLY DELETE CONTACT RECORD                 -->
    // ================================================================= -->
    @PostMapping("/delete-contact/{id}")
    public String deleteContactRecord(@PathVariable("id") Integer contactId, RedirectAttributes redirectAttributes) {
        try {
            if (contactRepository.existsById(contactId)) {
                contactRepository.deleteById(contactId);
                redirectAttributes.addFlashAttribute("successMessage", "Contact record permanently deleted.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Error: Contact record does not exist.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete contact record: " + e.getMessage());
        }

        return "redirect:/account/workspace";
    }

    // ================================================================= -->
    // 6. POST ACTION: SET PRIMARY CONTACT FOR ACCOUNT                   -->
    // ================================================================= -->
    @PostMapping("/set-primary-contact")
    public String setPrimaryContact(@RequestParam("accountId") Integer accountId,
                                    @RequestParam("contactId") Integer contactId,
                                    RedirectAttributes redirectAttributes) {
        try {
            Optional<Account> accountOpt = accountRepository.findById(accountId);
            if (accountOpt.isPresent()) {
                Account account = accountOpt.get();
                account.setPrimaryContactId(contactId);
                accountRepository.save(account);
                redirectAttributes.addFlashAttribute("successMessage", "Primary contact updated successfully.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Account not found.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error setting primary contact: " + e.getMessage());
        }
        return "redirect:/account/workspace";
    }

    // ================================================================= -->
    // 7. POST ACTION: UPDATE FULFILLMENT STATUS FOR SALES ORDER         -->
    // ================================================================= -->
    @PostMapping("/update-fulfillment-status")
    public String updateFulfillmentStatus(@RequestParam("orderId") Integer orderId,
                                          @RequestParam("fulfillmentStatus") String fulfillmentStatus,
                                          RedirectAttributes redirectAttributes) {
        try {
            Optional<SalesOrder> orderOpt = salesOrderRepository.findById(orderId);
            if (orderOpt.isPresent()) {
                SalesOrder order = orderOpt.get();
                order.setFulfillmentStatus(SalesOrder.FulfillmentStatus.valueOf(fulfillmentStatus));
                salesOrderRepository.save(order);
                redirectAttributes.addFlashAttribute("successMessage", "Fulfillment status updated to " + fulfillmentStatus + " for Order #" + orderId);
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Order ID " + orderId + " not found.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating status: " + e.getMessage());
        }
        return "redirect:/account/order-tracking";
    }

    // ================================================================= -->
    // 8. ORDER & PAYMENT TRACKING VIEW                                  -->
    // ================================================================= -->
    @GetMapping("/order-tracking")
    public String orderTracking(Authentication authentication, Model model) {
        String username = authentication.getName();
        User currentUser = userRepository.findByUsername(username);
        model.addAttribute("user", currentUser);

        List<SalesOrder> allOrders = salesOrderRepository.findAll();
        List<Invoice> allInvoices = invoiceRepository.findAll();
        List<Account> allAccounts = accountRepository.findAll();

        model.addAttribute("orders", allOrders);
        model.addAttribute("invoices", allInvoices);
        model.addAttribute("accounts", allAccounts);
        model.addAttribute("totalOrders", allOrders.size());
        model.addAttribute("totalInvoices", allInvoices.size());

        return "account/order-tracking";
    }
}
