package com.debtcollector.bff.module.workflow.service;

import com.debtcollector.bff.module.workflow.rules.SegmentationFact;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RulesServiceImpl implements IRulesService {

    private final KieContainer kieContainer;

    @Override
    public SegmentationFact evaluateSegmentation(SegmentationFact fact) {
        log.info("Drools: Démarrage de l'évaluation des règles pour le type client: {}", fact.getTypePersonne());

        KieSession kieSession = kieContainer.newKieSession();
        try {
            kieSession.insert(fact);
            int firedCount = kieSession.fireAllRules();
            log.info("Drools: {} règles ont été déclenchées avec succès. Log: {}", firedCount, fact.getDecisionLog());
        } finally {
            kieSession.dispose();
        }

        return fact;
    }
}
