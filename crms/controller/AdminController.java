package com.project.crms.controller;

import com.project.crms.model.Lead;
import com.project.crms.model.TaxConfig;
import com.project.crms.model.User;
import com.project.crms.repositories.AccountRepository;
import com.project.crms.repositories.LeadRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.repositories.TaxConfigRepository;
import com.project.crms.repositories.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private OpportunityRepository opportunityRepository;

    @Autowired
    private TaxConfigRepository taxConfigRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String TEMP_PASS = "CRMS@123";

    private void loadFormData(Model model) {
        model.addAttribute("roles", Arrays.asList("ADMIN", "SALES_MANAGER", "SALES_REP", "BILLING_ADMIN", "ACCOUNT_MANAGER", "LEAD_QUALIFIER"));
        model.addAttribute("domains", Arrays.asList("Cloud Services", "Cybersecurity", "Data Analytics", "Software Development", "IT Infrastructure"));
        model.addAttribute("managers", userRepository.findByRole("SALES_MANAGER"));
        model.addAttribute("currencies", Arrays.asList("INR", "USD", "EUR", "GBP"));
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByStatus("ACTIVE");
        long totalAccounts = accountRepository.count();
        long totalLeads = leadRepository.count();

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("activeUsers", activeUsers);
        model.addAttribute("totalAccounts", totalAccounts);
        model.addAttribute("totalLeads", totalLeads);

        // Revenue and closed lost
        java.math.BigDecimal totalRevenue = opportunityRepository.getTotalRevenue();
        long closedLost = opportunityRepository.countClosedLost();
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("closedLost", closedLost);

        // Role distribution
        List<String> roles = Arrays.asList("ADMIN", "SALES_MANAGER", "SALES_REP", "BILLING_ADMIN", "ACCOUNT_MANAGER", "LEAD_QUALIFIER");
        List<Long> roleCounts = roles.stream().map(r -> userRepository.countByRole(r)).collect(Collectors.toList());
        model.addAttribute("roleLabels", roles);
        model.addAttribute("roleCounts", roleCounts);

        // Lead status distribution
        Lead.LeadStatus[] statuses = Lead.LeadStatus.values();
        List<String> leadStatusLabels = Arrays.stream(statuses).map(Enum::name).collect(Collectors.toList());
        List<Long> leadStatusCounts = Arrays.stream(statuses)
                .map(s -> (long) leadRepository.findByLeadStatus(s).size())
                .collect(Collectors.toList());
        model.addAttribute("leadStatusLabels", leadStatusLabels);
        model.addAttribute("leadStatusCounts", leadStatusCounts);

        // Leads by domain
        List<Object[]> leadsByDomain = leadRepository.countLeadsByDomain();
        List<String> leadDomainLabels = leadsByDomain.stream().map(r -> (String) r[0]).collect(Collectors.toList());
        List<Long> leadDomainCounts = leadsByDomain.stream().map(r -> (Long) r[1]).collect(Collectors.toList());
        model.addAttribute("leadDomainLabels", leadDomainLabels);
        model.addAttribute("leadDomainCounts", leadDomainCounts);

        // Opportunities by domain
        List<Object[]> oppsByDomain = opportunityRepository.countOpportunitiesByDomain();
        List<String> oppDomainLabels = oppsByDomain.stream().map(r -> (String) r[0]).collect(Collectors.toList());
        List<Long> oppDomainCounts = oppsByDomain.stream().map(r -> ((Number) r[1]).longValue()).collect(Collectors.toList());
        model.addAttribute("oppDomainLabels", oppDomainLabels);
        model.addAttribute("oppDomainCounts", oppDomainCounts);

        // Revenue vs Lost by domain for line chart
        List<Object[]> revByDomain = opportunityRepository.revenueByDomain();
        List<Object[]> lostByDomain = opportunityRepository.lostByDomain();
        // Collect all domains
        List<String> allDomains = Arrays.asList("Cloud Services", "Cybersecurity", "Data Analytics", "Software Development", "IT Infrastructure");
        java.util.Map<String, Double> revMap = revByDomain.stream().collect(Collectors.toMap(r -> (String) r[0], r -> ((Number) r[1]).doubleValue(), (a, b) -> a));
        java.util.Map<String, Double> lostMap = lostByDomain.stream().collect(Collectors.toMap(r -> (String) r[0], r -> ((Number) r[1]).doubleValue(), (a, b) -> a));
        List<Double> revValues = allDomains.stream().map(d -> revMap.getOrDefault(d, 0.0)).collect(Collectors.toList());
        List<Double> lostValues = allDomains.stream().map(d -> lostMap.getOrDefault(d, 0.0)).collect(Collectors.toList());
        model.addAttribute("revLostDomains", allDomains);
        model.addAttribute("revValues", revValues);
        model.addAttribute("lostValues", lostValues);

        // All users for team activity
        model.addAttribute("allUsers", userRepository.findAll());

        return "admin/dashboard";
    }

    @GetMapping("/create-user")
    public String showForm(Model model) {
        model.addAttribute("user", new User());
        loadFormData(model);
        return "admin/create-user";
    }

    @GetMapping("/user-management")
    public String userManagement(Model model) {
        model.addAttribute("user", new User());
        loadFormData(model);
        model.addAttribute("allUsers", userRepository.findAll());
        return "admin/user-management";
    }

    @GetMapping("/accounts")
    public String accounts(Model model) {
        var accounts = accountRepository.findAll();
        long totalAccounts = accounts.size();
        long assignedManagers = accounts.stream().filter(a -> a.getAccountManagerId() != null).count();
        long assignedBilling = accounts.stream().filter(a -> a.getBillingAdminId() != null).count();
        long unassignedAccounts = accounts.stream().filter(a -> a.getAccountManagerId() == null || a.getBillingAdminId() == null).count();

        model.addAttribute("accounts", accounts);
        model.addAttribute("totalAccounts", totalAccounts);
        model.addAttribute("assignedManagers", assignedManagers);
        model.addAttribute("assignedBilling", assignedBilling);
        model.addAttribute("unassignedAccounts", unassignedAccounts);
        model.addAttribute("accountManagers", userRepository.findByRole("ACCOUNT_MANAGER"));
        model.addAttribute("billingAdmins", userRepository.findByRole("BILLING_ADMIN"));
        return "admin/accounts";
    }

    @PostMapping("/assign-account")
    public String assignAccount(@RequestParam Integer accountId,
                                @RequestParam(required = false) Integer accountManagerId,
                                @RequestParam(required = false) Integer billingAdminId) {
        accountRepository.findById(accountId).ifPresent(account -> {
            if (accountManagerId != null) account.setAccountManagerId(accountManagerId);
            if (billingAdminId != null) account.setBillingAdminId(billingAdminId);
            accountRepository.save(account);
        });
        return "redirect:/admin/accounts?assigned=" + accountId;
    }

    @PostMapping("/unassign-account")
    public String unassignAccount(@RequestParam Integer accountId, @RequestParam String field) {
        accountRepository.findById(accountId).ifPresent(account -> {
            if ("manager".equals(field)) account.setAccountManagerId(null);
            if ("billing".equals(field)) account.setBillingAdminId(null);
            accountRepository.save(account);
        });
        return "redirect:/admin/accounts?unassigned=" + accountId;
    }

    @PostMapping("/delete-account")
    public String deleteAccount(@RequestParam Integer accountId) {
        accountRepository.deleteById(accountId);
        return "redirect:/admin/accounts?deleted=true";
    }

    @GetMapping("/configuration")
    public String configuration(Model model) {
        model.addAttribute("taxConfigs", taxConfigRepository.findAll());
        model.addAttribute("accountManagers", userRepository.findByRole("ACCOUNT_MANAGER"));
        model.addAttribute("billingAdmins", userRepository.findByRole("BILLING_ADMIN"));
        return "admin/configuration";
    }

    @PostMapping("/save-tax")
    public String saveTax(@RequestParam String currency, @RequestParam String taxLabel,
                          @RequestParam Double taxPercentage) {
        TaxConfig config = taxConfigRepository.findByCurrency(currency).orElse(new TaxConfig());
        config.setCurrency(currency);
        config.setTaxLabel(taxLabel);
        config.setTaxPercentage(taxPercentage);
        taxConfigRepository.save(config);
        return "redirect:/admin/configuration?saved=" + currency;
    }

    // Removed save-discount endpoint and maxDiscount logic as maxDiscount is not part of TaxConfig anymore.

    @PostMapping("/delete-tax")
    public String deleteTax(@RequestParam Long taxId) {
        taxConfigRepository.deleteById(taxId);
        return "redirect:/admin/configuration?taxDeleted=true";
    }

    @GetMapping("/manage-users")
    public String manageUsers(Model model) {
        model.addAttribute("allUsers", userRepository.findAll());
        model.addAttribute("roles", Arrays.asList("ADMIN", "SALES_MANAGER", "SALES_REP", "BILLING_ADMIN", "ACCOUNT_MANAGER", "LEAD_QUALIFIER"));
        return "admin/manage-users";
    }

    @PostMapping("/change-role")
    public String changeRole(@RequestParam Long userId, @RequestParam String newRole) {
        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            user.setRole(newRole);
            userRepository.save(user);
        }
        return "redirect:/admin/user-management?roleChanged=" + userId;
    }

    @PostMapping("/delete-user")
    public String deleteUser(@RequestParam Long userId) {
        userRepository.deleteById(userId);
        return "redirect:/admin/user-management?deleted=true";
    }

    @PostMapping("/create-user")
    public String saveUser(@Valid @ModelAttribute("user") User user, BindingResult result, Model model) {
       
        if (result.hasErrors()) {
            loadFormData(model);
            model.addAttribute("allUsers", userRepository.findAll());
            return "admin/user-management";
        }

        if (userRepository.findByUsername(user.getUsername()) != null) {
            result.rejectValue("username", "error.user", "This username is already taken");
            loadFormData(model);
            model.addAttribute("allUsers", userRepository.findAll());
            return "admin/user-management";
        }

        try {
            user.setPassword(passwordEncoder.encode(TEMP_PASS));
            user.setStatus("ACTIVE");
            
            User savedUser = userRepository.save(user);
            int generatedEmpId = 100000 + savedUser.getId().intValue();
            savedUser.setEmployeeId(generatedEmpId);
            savedUser.setEmail(generatedEmpId + "@technova.com");
            
            userRepository.save(savedUser);
            
            if ("BILLING_ADMIN".equals(savedUser.getRole()) && savedUser.getCurrency() != null) {
                for (com.project.crms.model.Account acct : accountRepository.findAll()) {
                    if (acct.getBillingAdminId() == null && savedUser.getCurrency().equals(acct.getCurrency())) {
                        acct.setBillingAdminId(savedUser.getId().intValue());
                        accountRepository.save(acct);
                    }
                }
            }
            
            return "redirect:/admin/user-management?success=" + generatedEmpId;
            
        } catch (Exception e) {
            model.addAttribute("dbError", "Database error: " + e.getMessage());
            loadFormData(model);
            model.addAttribute("allUsers", userRepository.findAll());
            return "admin/user-management";
        }
    }
}