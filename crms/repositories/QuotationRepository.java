package com.project.crms.repositories;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.project.crms.model.Quotation;

public interface QuotationRepository extends JpaRepository<Quotation, Integer> {

    List<Quotation> findByOpportunityIdOrderByVersionNumberAsc(Integer opportunityId);

    @Query("SELECT COALESCE(MAX(q.versionNumber), 0) FROM Quotation q WHERE q.opportunityId = :opportunityId")
    Integer findMaxVersionByOpportunityId(@Param("opportunityId") Integer opportunityId);

    @Query("SELECT COALESCE(MAX(q.quotationId), 0) FROM Quotation q")
    Integer findMaxQuotationId();

    // ADD THIS LINE TO FIX THE ERROR
    boolean existsByOpportunityId(Integer opportunityId);
}