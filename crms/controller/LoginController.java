package com.project.crms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
public class LoginController {
    private static final Logger logger = LoggerFactory.getLogger(LoginController.class);
    
    @GetMapping("/login")
    public String login() {
        logger.info("GET /login called");
        return "auth/login"; // Points to templates/login.html
    }
    
    @GetMapping("/")
    public String home() {
        logger.info("GET / called, redirecting to /login");
        return "redirect:/login";
    }
   
}