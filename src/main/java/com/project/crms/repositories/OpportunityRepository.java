package com.project.crms.repositories;

import com.project.crms.dto.OpportunityDetailDto;
import com.project.crms.model.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface OpportunityRepository extends JpaRepository<Opportunity, Integer> {
	
	List<Opportunity> findByAssignedToIn(List<Integer> assignedToIds);
    
    @Query(value = "SELECT o.`opportunityId` as opportunityId, o.name as name, o.stage as stage, " +
                    "o.value as value, o.`currencyCode` as currencyCode, o.`expectedCloseDate` as expectedCloseDate, " +
                    "o.`closeProbability` as closeProbability, " +
                    "l.`companyName` as companyName, l.`leadName` as contactName, " +
                    "l.`contactInfo` as contactInfo, l.description as description, " +
                    "0 as daysInStage " +
                    "FROM Opportunity o " +
                    "INNER JOIN leadx l ON o.`leadId` = l.`leadId` " +
                    "WHERE o.`assignedTo` = :repId", nativeQuery = true)
    List<OpportunityDetailDto> findBySalesRepId(@Param("repId") Integer repId);

    @Modifying
    @Transactional
    @Query(value = "UPDATE opportunity SET stage = :stage, closeProbability = :prob WHERE opportunityId = :id", nativeQuery = true)
    void updateOpportunityStageRaw(@Param("id") Integer id, @Param("stage") String stage, @Param("prob") Integer prob);

    // Fixed spring data tracking methods to reference leadId instead of accountId
    List<Opportunity> findByLeadIdInAndStageNotIn(List<Integer> leadIds, List<String> excludedStages);
    List<Opportunity> findByLeadIdInAndStage(List<Integer> leadIds, String stage);
    List<Opportunity> findByLeadId(Integer leadId);
    List<Opportunity> findByAssignedToAndStage(Integer assignedTo, String stage);
    List<Opportunity> findByAssignedToAndStageNotIn(Integer assignedTo, List<String> excludedStages);
    
    // --- Added methods for Dashboard Calculations ---
    
    // This method resolves the "undefined" error in your controller
    long countByAssignedToInAndStage(List<Integer> repIds, String stage);

    // Total Pipeline (Sum of specific stages)
    @Query("SELECT COALESCE(SUM(o.value), 0) FROM Opportunity o WHERE o.assignedTo IN :repIds AND o.stage IN ('PROSPECTING', 'PROPOSAL', 'NEGOTIATION')")
    BigDecimal getTotalPipeline(@Param("repIds") List<Integer> repIds);

    // Total Won (Sum of closed won)
    @Query("SELECT COALESCE(SUM(o.value), 0) FROM Opportunity o WHERE o.assignedTo IN :repIds AND o.stage = 'CLOSED_WON'")
    BigDecimal getTotalWon(@Param("repIds") List<Integer> repIds);

    // Count by stage for the Donut Chart
    @Query("SELECT o.stage, COUNT(o) FROM Opportunity o WHERE o.assignedTo IN :repIds GROUP BY o.stage")
    List<Object[]> countDealsByStage(@Param("repIds") List<Integer> repIds);

    // Count opportunities by domain (via lead's interest field)
    @Query(value = "SELECT l.interest, COUNT(o.opportunityId) FROM Opportunity o INNER JOIN leadx l ON o.leadId = l.leadId WHERE l.interest IS NOT NULL GROUP BY l.interest", nativeQuery = true)
    List<Object[]> countOpportunitiesByDomain();

    // Global total revenue (all CLOSED_WON)
    @Query("SELECT COALESCE(SUM(o.value), 0) FROM Opportunity o WHERE o.stage = 'CLOSED_WON'")
    BigDecimal getTotalRevenue();

    // Global closed lost count
    @Query("SELECT COUNT(o) FROM Opportunity o WHERE o.stage = 'CLOSED_LOST'")
    long countClosedLost();

    // Revenue by domain (CLOSED_WON grouped by lead interest)
    @Query(value = "SELECT l.interest, COALESCE(SUM(o.value),0) FROM Opportunity o INNER JOIN leadx l ON o.leadId = l.leadId WHERE o.stage = 'CLOSED_WON' AND l.interest IS NOT NULL GROUP BY l.interest", nativeQuery = true)
    List<Object[]> revenueByDomain();

    // Lost by domain (CLOSED_LOST grouped by lead interest)
    @Query(value = "SELECT l.interest, COALESCE(SUM(o.value),0) FROM Opportunity o INNER JOIN leadx l ON o.leadId = l.leadId WHERE o.stage = 'CLOSED_LOST' AND l.interest IS NOT NULL GROUP BY l.interest", nativeQuery = true)
    List<Object[]> lostByDomain();
}