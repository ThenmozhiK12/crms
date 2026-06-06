package com.project.crms;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.project.crms.exception.InvalidReassignmentException;
import com.project.crms.model.Lead;
import com.project.crms.model.Opportunity;
import com.project.crms.repositories.LeadRepository;
import com.project.crms.repositories.OpportunityRepository;
import com.project.crms.repositories.QuotationRepository;
import com.project.crms.repositories.UserRepository;
import com.project.crms.service.CurrencyConversionService;
import com.project.crms.service.ManagerService;

@ExtendWith(MockitoExtension.class)
class ManagerServiceTest {
    @Mock
    private OpportunityRepository opportunityRepository;
    @Mock
    private LeadRepository leadRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private QuotationRepository quotationRepository;
    @Mock
    private CurrencyConversionService currencyConversionService;
    @InjectMocks
    private ManagerService managerService;
    private Opportunity activeOpportunity;
    private Lead testLead;

    @BeforeEach
    void setUp() {
        activeOpportunity = new Opportunity();
        activeOpportunity.setOpportunityId(1);
        activeOpportunity.setStage("PROSPECTING");
        activeOpportunity.setLeadId(100);
        activeOpportunity.setAssignedTo(1);

        testLead = new Lead();
        testLead.setLeadId(100);
        testLead.setLeadName("Test Lead");
        testLead.setAssignedTo(1);
    }

    @Test
    void testReassignOpportunity_Success() {

        Integer opportunityId = 1;
        Integer newRepId = 2;
        
        when(opportunityRepository.findById(opportunityId))
                .thenReturn(Optional.of(activeOpportunity));
        when(leadRepository.findById(100))
                .thenReturn(Optional.of(testLead));

        // When
        managerService.reassignOpportunity(opportunityId, newRepId);

        // Then
        assertEquals(2, activeOpportunity.getAssignedTo());
        assertEquals(2, testLead.getAssignedTo());
        verify(opportunityRepository, times(1)).save(activeOpportunity);
        verify(leadRepository, times(1)).save(testLead);
    }


    @Test
    void testReassignOpportunity_ThrowsException_WhenClosedWon() {
 
        Integer opportunityId = 2;
        Integer newRepId = 3;
        
        Opportunity closedOpp = new Opportunity();
        closedOpp.setOpportunityId(2);
        closedOpp.setStage("CLOSED_WON");
        closedOpp.setAssignedTo(1);

        when(opportunityRepository.findById(opportunityId))
                .thenReturn(Optional.of(closedOpp));

        // When & Then
        assertThrows(InvalidReassignmentException.class, () -> {
            managerService.reassignOpportunity(opportunityId, newRepId);
        });
        
        verify(opportunityRepository, never()).save(any());
    }


    @Test
    void testReassignOpportunity_ThrowsException_WhenNotFound() {
        // Given
        Integer opportunityId = 999;
        Integer newRepId = 2;

        when(opportunityRepository.findById(opportunityId))
                .thenReturn(Optional.empty());

        // When & Then
        assertThrows(InvalidReassignmentException.class, () -> {
            managerService.reassignOpportunity(opportunityId, newRepId);
        });
        
        verify(opportunityRepository, never()).save(any());
    }
}
