package com.project.crms.repositories;

import com.project.crms.model.Lead;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface LeadRepository extends JpaRepository<Lead, Integer> {
    List<Lead> findAllByAssignedToIsNull();
    List<Lead> findByLeadStatus(Lead.LeadStatus status);
    List<Lead> findByAssignedToAndLeadStatus(Integer assignedTo, Lead.LeadStatus status);
    List<Lead> findByAssignedTo(Integer assignedTo);
    List<Lead> findByAssignedToIn(List<Integer> assignedToIds);

    @Query("SELECT l.interest, COUNT(l) FROM Lead l WHERE l.interest IS NOT NULL GROUP BY l.interest")
    List<Object[]> countLeadsByDomain();
}