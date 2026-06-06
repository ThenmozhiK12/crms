package com.project.crms.controller;

import com.project.crms.model.User;
import com.project.crms.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
public class PasswordController {

    private static final Logger logger = LoggerFactory.getLogger(PasswordController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/change-password")
    public String showChangePasswordForm() {
        logger.info("GET /change-password called");
        return "auth/change-password"; 
    }

    @PostMapping("/update-password")
    public String updatePassword(@RequestParam("newPassword") String newPassword, 
                                 @RequestParam("confirmPassword") String confirmPassword,
                                 RedirectAttributes redirectAttributes) {
        logger.info("POST /update-password called");
        // 1. Check if passwords match
        if (!newPassword.equals(confirmPassword)) {
            logger.debug("Password mismatch for update-password");
            redirectAttributes.addFlashAttribute("error", "Passwords do not match!");
            return "redirect:/change-password";
        }

        // 2. Strict Validation Logic
        // Length check
        if (newPassword.length() < 8) {
            logger.debug("Password too short for update-password");
            redirectAttributes.addFlashAttribute("error", "Password must be at least 8 characters long!");
            return "redirect:/change-password";
        }

        // Complexity check: Must contain at least one uppercase letter and one digit
        if (!newPassword.matches(".*[A-Z].*") || !newPassword.matches(".*[0-9].*")) {
            logger.debug("Password complexity not met for update-password");
            redirectAttributes.addFlashAttribute("error", "Password must contain at least one uppercase letter and one number!");
            return "redirect:/change-password";
        }

        // 3. Get the currently logged-in username
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        logger.info("User '{}' attempting password update", username);
        User user = userRepository.findByUsername(username);

        if (user != null) {
            // 4. Encrypt and save the new password
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);
            logger.info("Password updated for user '{}', logging out", username);
            // 5. Logout the user so they have to log in with the new password
            SecurityContextHolder.clearContext();
            return "redirect:/login?passwordChanged";
        }

        logger.error("User not found for password update: {}", username);
        return "redirect:/login";
    }
}