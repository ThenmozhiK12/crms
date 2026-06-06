package com.project.crms.security;

import com.project.crms.model.User;
import com.project.crms.repositories.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
public class CustomLoginHandler implements AuthenticationSuccessHandler {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, 
                                        Authentication authentication) throws IOException {
        
        String username = authentication.getName();
        User user = userRepository.findByUsername(username);

        // Generate JWT token and set as HttpOnly cookie
        String token = jwtUtil.generateToken(username, user.getRole());
        Cookie jwtCookie = new Cookie("CRMS_JWT", token);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setSecure(false); // Set to true in production with HTTPS
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(60); //10mins
        response.addCookie(jwtCookie);

        // Existing redirect logic
        if (passwordEncoder.matches("CRMS@123", user.getPassword())) {
            response.sendRedirect("/change-password");
        } else {
            String role = user.getRole();
            if ("ADMIN".equals(role)) response.sendRedirect("/admin/dashboard");
            else if ("SALES_MANAGER".equals(role)) response.sendRedirect("/manager/dashboard");
            else if ("LEAD_QUALIFIER".equals(role)) response.sendRedirect("/qa/dashboard");
            else if ("SALES_REP".equals(role)) response.sendRedirect("/salesrep/dashboard");
            else if ("BILLING_ADMIN".equals(role)) response.sendRedirect("/billing/dashboard");
            else if ("ACCOUNT_MANAGER".equals(role)) response.sendRedirect("/account/dashboard");
            else response.sendRedirect("/dashboard");
        }
    }
}