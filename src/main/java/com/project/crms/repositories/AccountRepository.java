package com.project.crms.repositories;

import com.project.crms.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Integer> {
    // Check for existing company records by exact name
    Optional<Account> findByAccountName(String accountName);
}