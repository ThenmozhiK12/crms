package com.project.crms.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.project.crms.dto.SalesRepPerformanceDto;
import com.project.crms.dto.PipelineTrackDto;
import com.project.crms.dto.QuoteApprovalDashboardDto;
import com.project.crms.dto.OpportunityDetailDto;
import com.project.crms.model.Lead;
import com.project.crms.model.Lead.LeadStatus;
import com.project.crms.model.Opportunity;
import com.project.crms.model.Quotation;
import com.project.crms.model.User;
import com.project.crms.repositories.LeadRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.UserRepository;
import com.project.crms.exception.InvalidReassignmentException;

@Service
public class ManagerService {
    private static final Logger logger = LoggerFactory.getLogger(ManagerService.class);

    @Autowired private LeadRepository leadRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private QuotationRepository quotationRepository;
    @Autowired private CurrencyConversionService currencyConversionService;

    public List<User> getRepsByManager(Long managerId) {
        List<User> reps = userRepository.findByManagerId(managerId);
        if (reps == null || reps.isEmpty()) {
            User manager = userRepository.findById(managerId).orElse(null);
            if (manager != null && manager.getDomain() != null) {
                reps = userRepository.findByDomainAndRole(manager.getDomain(), "SALES_REP");
            }
        }
        return reps != null ? reps : new ArrayList<>();
    }
    
    public Map<String, Object> getDashboardMetrics(Long managerId) {
        Map<String, Object> metrics = new HashMap<>();
        List<User> managedReps = getRepsByManager(managerId);

        metrics.put("totalPipeline", BigDecimal.ZERO);
        metrics.put("totalWon", BigDecimal.ZERO);
        metrics.put("winRate", "0.0");
        metrics.put("avgDealSize", BigDecimal.ZERO);
        metrics.put("topReps", new ArrayList<>());

        Map<String, Long> counts = new HashMap<>();
        counts.put("PROSPECTING", 0L);
        counts.put("PROPOSAL", 0L);
        counts.put("NEGOTIATION", 0L);
        counts.put("CLOSED_WON", 0L);
        counts.put("CLOSED_LOST", 0L);
        metrics.put("counts", counts);

        if (managedReps != null && !managedReps.isEmpty()) {
            List<Integer> repIds = managedReps.stream().map(u -> u.getId().intValue()).collect(Collectors.toList());
            List<SalesRepPerformanceDto> performanceData = getSalesTeamPerformanceMetrics(managerId);
            
            BigDecimal totalPipeline = BigDecimal.ZERO;
            BigDecimal totalWon = BigDecimal.ZERO;
            long totalWonCount = 0;
            long totalLostCount = 0;

            for (SalesRepPerformanceDto repDto : performanceData) {
                totalPipeline = totalPipeline.add(repDto.getTotalPipelineValue());
                totalWon = totalWon.add(repDto.getClosedDealValue());
                totalWonCount += repDto.getClosedDealsCount();
                
                if (repDto.getClosedLostOpportunitiesList() != null) {
                    totalLostCount += repDto.getClosedLostOpportunitiesList().size();
                }
            }

            double winRate = (totalWonCount + totalLostCount > 0) ? (double) totalWonCount / (totalWonCount + totalLostCount) * 100 : 0.0;
            BigDecimal avgDealSize = (totalWonCount > 0) ? totalWon.divide(BigDecimal.valueOf(totalWonCount), 2, java.math.RoundingMode.HALF_UP) : BigDecimal.ZERO;

            List<Object[]> stageData = opportunityRepository.countDealsByStage(repIds);
            for (Object[] obj : stageData) {
                String stage = obj[0].toString();
                if (counts.containsKey(stage)) counts.put(stage, (Long) obj[1]);
            }

            metrics.put("totalPipeline", totalPipeline);
            metrics.put("totalWon", totalWon);
            metrics.put("winRate", String.format("%.1f", winRate));
            metrics.put("avgDealSize", avgDealSize);
            metrics.put("topReps", performanceData);
            logger.info("Dashboard metrics calculated successfully for managerId={}", managerId);
        }
        return metrics;
    }
    
    private BigDecimal calculateOppsValueInINR(List<Opportunity> opps) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Opportunity opp : opps) {
            if (opp.getValue() != null) {
                sum = sum.add(currencyConversionService.convertToINR(opp.getValue(), opp.getCurrencyCode()));
            }
        }
        return sum;
    }
    
    
    public List<SalesRepPerformanceDto> getSalesTeamPerformanceMetrics(Long managerId) {
        logger.info("Executing optimized performance telemetry lookup for managerId={}", managerId);
        List<SalesRepPerformanceDto> performanceList = new ArrayList<>();
        List<User> reps = getRepsByManager(managerId);

        if (reps.isEmpty()) return performanceList;

        List<Integer> repIds = reps.stream().map(r -> r.getId().intValue()).collect(Collectors.toList());

        List<Lead> allLeadsForTeam = leadRepository.findByAssignedToIn(repIds);
        List<Opportunity> allOppsForTeam = opportunityRepository.findByAssignedToIn(repIds);

        Map<Integer, List<Lead>> leadsByRepMap = allLeadsForTeam.stream()
                .collect(Collectors.groupingBy(Lead::getAssignedTo));
                
        Map<Integer, List<Opportunity>> oppsByRepMap = allOppsForTeam.stream()
                .collect(Collectors.groupingBy(Opportunity::getAssignedTo));

        Map<Integer, Lead> leadByIdMap = allLeadsForTeam.stream()
                .collect(Collectors.toMap(Lead::getLeadId, l -> l, (v1, v2) -> v1));

        for (User rep : reps) {
            SalesRepPerformanceDto dto = new SalesRepPerformanceDto();
            Integer repId = rep.getId().intValue();

            dto.setId(rep.getId());
            dto.setEmployeeId(rep.getEmployeeId());
            dto.setFullName(rep.getFullName());
            dto.setEmail(rep.getEmail());

            List<Lead> repsLeads = leadsByRepMap.getOrDefault(repId, new ArrayList<>());
            List<Opportunity> repsOpps = oppsByRepMap.getOrDefault(repId, new ArrayList<>());

            int assignedCount = repsLeads.size();
            int qualifiedCount = (int) repsLeads.stream().filter(l -> l.getLeadStatus() == LeadStatus.QUALIFIED).count();

            dto.setAssignedLeadsCount(assignedCount);
            dto.setQualifiedLeadsCount(qualifiedCount);

            List<Opportunity> activeOpps = new ArrayList<>();
            List<Opportunity> closedWonOpps = new ArrayList<>();
            List<Opportunity> closedLostOpps = new ArrayList<>();

            for (Opportunity opp : repsOpps) {
                String stage = opp.getStage();
                if ("CLOSED_WON".equalsIgnoreCase(stage)) {
                    closedWonOpps.add(opp);
                } else if ("CLOSED_LOST".equalsIgnoreCase(stage)) {
                    closedLostOpps.add(opp);
                } else {
                    activeOpps.add(opp);
                }
            }

            dto.setActiveOpportunitiesCount(activeOpps.size());
            dto.setClosedDealsCount(closedWonOpps.size());

            enrichOppsWithMap(activeOpps, leadByIdMap);
            enrichOppsWithMap(closedWonOpps, leadByIdMap);
            enrichOppsWithMap(closedLostOpps, leadByIdMap);

            BigDecimal pipelineSum = calculateOppsValueInINR(activeOpps);
            BigDecimal closedWonSum = calculateOppsValueInINR(closedWonOpps);
            
            dto.setTotalPipelineValue(pipelineSum);
            dto.setClosedDealValue(closedWonSum);

            double totalFinalizedDeals = closedWonOpps.size() + closedLostOpps.size();
            double conversionRate = 0.0;
            if (totalFinalizedDeals > 0) {
                conversionRate = ((double) closedWonOpps.size() / totalFinalizedDeals) * 100.0;
            } else if (assignedCount > 0) {
                conversionRate = ((double) closedWonOpps.size() / assignedCount) * 100.0;
            }
            dto.setConversionRate(conversionRate);

            int targetBaseline = 10;
            int progressPercent = (closedWonOpps.size() * 100) / targetBaseline;
            dto.setTargetProgressPercent(Math.min(progressPercent, 100));
            dto.setActiveOpportunitiesList(activeOpps);
            dto.setClosedWonOpportunitiesList(closedWonOpps);
            dto.setClosedLostOpportunitiesList(closedLostOpps);

            performanceList.add(dto);
        }
        return performanceList;
    }

    public Map<String, List<QuoteApprovalDashboardDto>> getSortedQuotationsForTeam(List<User> managedReps) {
        List<QuoteApprovalDashboardDto> pendingApprovals = new ArrayList<>();
        List<QuoteApprovalDashboardDto> historicalLogs = new ArrayList<>();

        List<Quotation.QuoteStatus> postReviewStatuses = Arrays.asList(
            Quotation.QuoteStatus.REVIEWED,
            Quotation.QuoteStatus.SENT,
            Quotation.QuoteStatus.APPROVED,
            Quotation.QuoteStatus.REJECTED
        );

        for (User rep : managedReps) {
            List<OpportunityDetailDto> repOpps = opportunityRepository.findBySalesRepId(rep.getId().intValue());
            for (OpportunityDetailDto opp : repOpps) {
                List<Quotation> quotes = quotationRepository.findByOpportunityIdOrderByVersionNumberAsc(opp.getOpportunityId());
                if (quotes != null) {
                    for (Quotation q : quotes) {
                        if (q.getStatus() == Quotation.QuoteStatus.PENDING_REVIEW) {
                            pendingApprovals.add(new QuoteApprovalDashboardDto(q, opp, rep.getFullName()));
                        } 
                        else if (postReviewStatuses.contains(q.getStatus())) {
                         
                            if (q.getStatus() == Quotation.QuoteStatus.REVIEWED || q.getManagerNotes() != null ) {
                                historicalLogs.add(new QuoteApprovalDashboardDto(q, opp, rep.getFullName()));
                            }
                        }
                    }
                }
            }
        }

        Map<String, List<QuoteApprovalDashboardDto>> results = new HashMap<>();
        results.put("pending", pendingApprovals);
        results.put("historical", historicalLogs);
        return results;
    }

    public Map<String, Object> getPipelineTrackDataForTeam(List<User> salesReps) {
        List<Integer> repIds = salesReps.stream().map(r -> r.getId().intValue()).collect(Collectors.toList());
        List<PipelineTrackDto> allocatedTrackList = new ArrayList<>();
        int runningPendingReviewCount = 0;

        List<Lead> allLeadsForTeam = leadRepository.findByAssignedToIn(repIds);
        List<Opportunity> allOppsForTeam = opportunityRepository.findByAssignedToIn(repIds);

        Map<Integer, List<Opportunity>> oppsByLeadIdMap = allOppsForTeam.stream()
                .collect(Collectors.groupingBy(Opportunity::getLeadId));

        for (Lead lead : allLeadsForTeam) {
            if (lead.getLeadStatus() == LeadStatus.LOST) {
                continue; 
            }

            PipelineTrackDto trackItem = new PipelineTrackDto();
            trackItem.setLeadId(lead.getLeadId());
            trackItem.setName(lead.getLeadName());
            trackItem.setCompanyName(lead.getCompanyName() != null && !lead.getCompanyName().isEmpty() ? lead.getCompanyName() : "---");
            trackItem.setAssignedTo(lead.getAssignedTo());

            if (lead.getLeadStatus() == LeadStatus.QUALIFIED) {
                List<Opportunity> opps = oppsByLeadIdMap.getOrDefault(lead.getLeadId(), new ArrayList<>());

                if (!opps.isEmpty()) {
                    Opportunity matchedOpp = opps.get(0);
                    trackItem.setOpportunityId(matchedOpp.getOpportunityId());
                    trackItem.setDisplayStatus(matchedOpp.getStage());
                    
                    runningPendingReviewCount += quotationRepository.findByOpportunityIdOrderByVersionNumberAsc(matchedOpp.getOpportunityId())
                        .stream().filter(q -> q.getStatus() == Quotation.QuoteStatus.PENDING_REVIEW).count();
                    
                    trackItem.setReassignable(!("CLOSED_WON".equalsIgnoreCase(matchedOpp.getStage()) || "CLOSED_LOST".equalsIgnoreCase(matchedOpp.getStage())));
                } else {
                    trackItem.setDisplayStatus("PROSPECTING");
                    trackItem.setReassignable(true);
                }
            } else {
                trackItem.setDisplayStatus(lead.getLeadStatus().name());
                trackItem.setReassignable(true);
            }

            allocatedTrackList.add(trackItem);
        }

        List<PipelineTrackDto> filterassigned=allocatedTrackList.stream().filter(track-> "ASSIGNED".equals(track.getDisplayStatus())).toList();
        		
        		
        Map<String, Object> trackData = new HashMap<>();
        
        trackData.put("allocatedList", filterassigned);
        trackData.put("pendingQuotesCount", runningPendingReviewCount);
        return trackData;
    }

   
    @Transactional
    public void reassignOpportunity(Integer opportunityId, Integer newRepId) {
        Opportunity opp = opportunityRepository.findById(opportunityId).orElse(null);
        if (opp == null) {
            logger.error("Opportunity not found for reassignment: opportunityId={}", opportunityId);
            throw new InvalidReassignmentException("Opportunity not found for reassignment", opportunityId, "NOT_FOUND");
        }
        if ("CLOSED_WON".equalsIgnoreCase(opp.getStage()) || "CLOSED_LOST".equalsIgnoreCase(opp.getStage())) {
            logger.warn("Cannot reassign closed opportunity: opportunityId={}, stage={}", opportunityId, opp.getStage());
            throw new InvalidReassignmentException(
                "Cannot reassign closed opportunity", 
                opportunityId, 
                "Opportunity status is " + opp.getStage()
            );
        }
        
        opp.setAssignedTo(newRepId);
        opportunityRepository.save(opp);
        
        Lead lead = leadRepository.findById(opp.getLeadId()).orElse(null);
        if (lead != null) {
            lead.setAssignedTo(newRepId);
            leadRepository.save(lead);
        }
    }

    private void enrichOppsWithMap(List<Opportunity> opps, Map<Integer, Lead> leadMap) {
        for (Opportunity opp : opps) {
            Lead match = leadMap.get(opp.getLeadId());
            if (match != null) {
                opp.setCompanyName(match.getCompanyName());
                if (opp.getName() == null || opp.getName().isEmpty()) {
                    opp.setName(match.getCompanyName());
                }
            }
        }
    }

   
}