package com.project.crms.repositories;

import com.project.crms.model.Contact;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContactRepository extends JpaRepository<Contact, Integer> {
    List<Contact> findByAccount_AccountId(Integer accountId);
}