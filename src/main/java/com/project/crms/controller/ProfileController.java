package com.project.crms.controller;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.project.crms.model.User;
import com.project.crms.repositories.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
public class ProfileController {

    private static final Logger logger = LoggerFactory.getLogger(ProfileController.class);

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/profile")
    public String showProfile(Model model, Principal principal) {
        String username = principal.getName();
        logger.info("User '{}' accessed profile page", username);
        try {
            User currentUser = userRepository.findByUsername(username);
            logger.debug("Loaded user: {}", currentUser);
            model.addAttribute("user", currentUser);
            return "fragments/profile";
        } catch (Exception e) {
            logger.error("Error loading profile for user '{}': {}", username, e.getMessage(), e);
            return "error";
        }
    }
}
