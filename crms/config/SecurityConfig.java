package com.project.crms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.project.crms.security.CustomLoginHandler;
import com.project.crms.security.JwtAuthenticationFilter;

import org.springframework.beans.factory.annotation.Autowired;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Autowired
	private CustomLoginHandler loginHandler;

	@Autowired
	private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
//        
//        	.sessionManagement(session -> session
//                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
//            )
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
            		.requestMatchers("/login", "/change-password", "/update-password", "/css/**", "/js/**").permitAll()
            	    .requestMatchers("/admin/**").hasAuthority("ADMIN")
            	    .requestMatchers("/manager/**").hasAuthority("SALES_MANAGER")
            	    .requestMatchers("/salesrep/**", "/rep/**").hasAuthority("SALES_REP")
            	    .requestMatchers("/billing/**").hasAuthority("BILLING_ADMIN")
            	    .requestMatchers("/account/**").hasAuthority("ACCOUNT_MANAGER")
            	    .requestMatchers("/qa/**").hasAuthority("LEAD_QUALIFIER")
            	    .anyRequest().authenticated()
            	)
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(loginHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .deleteCookies("CRMS_JWT")
                .permitAll()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}