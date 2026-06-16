package com.debtcollector.bff.module.workflow.service;

import com.debtcollector.bff.module.workflow.rules.SegmentationFact;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DroolsSegmentationTest {

    @Mock private KieContainer kieContainer;
    @Mock private KieSession kieSession;

    private RulesServiceImpl rulesService;

    @BeforeEach
    void setUp() {
        rulesService = new RulesServiceImpl(kieContainer);
    }

    @Test
    void testEvaluateSegmentationSuccess() {
        SegmentationFact fact = new SegmentationFact();
        fact.setTypePersonne("PHYSIQUE");
        fact.setEcheancesImpayees(5);

        when(kieContainer.newKieSession()).thenReturn(kieSession);
        when(kieSession.fireAllRules()).thenReturn(2);

        SegmentationFact result = rulesService.evaluateSegmentation(fact);

        assertNotNull(result);
        verify(kieContainer, times(1)).newKieSession();
        verify(kieSession, times(1)).insert(fact);
        verify(kieSession, times(1)).fireAllRules();
        verify(kieSession, times(1)).dispose();
    }
}
