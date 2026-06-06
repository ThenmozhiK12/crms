package com.project.crms.repositories;

import com.project.crms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
            // Find the first user by role and domain (for account manager assignment)
            User findFirstByRoleAndDomain(String role, String domain);
    User findByUsername(String username);
    
    // Finds all Sales Reps assigned to a specific Manager
    List<User> findByManagerId(Long managerId);
    
    // Find active reps under a manager
    List<User> findByManagerIdAndStatus(Long managerId, String status);
    
    // Used for the Round Robin logic
    List<User> findByManagerIdAndRole(Long managerId, String role);
    List<User> findByDomainAndRole(String domain, String role);

    // To get all managers for the "Change Manager" dropdown
    List<User> findByRole(String role);

    long countByStatus(String status);
    long countByRole(String role);
    
    List<User> findByRoleAndCurrency(String role, String currency);
}