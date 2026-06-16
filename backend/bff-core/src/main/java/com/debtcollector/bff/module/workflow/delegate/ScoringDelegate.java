package com.debtcollector.bff.module.workflow.delegate;

import com.debtcollector.bff.module.scoring.dto.ScoringResponseDto;
import com.debtcollector.bff.module.scoring.service.IScoringService;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ScoringDelegate implements JavaDelegate, ApplicationContextAware {

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        context = applicationContext;
    }

    @Override
    public void execute(DelegateExecution execution) {
        Long dossierId = (Long) execution.getVariable("dossierId");
        log.info("BPMN: Exécution du ScoringDelegate pour le dossier ID {}", dossierId);

        if (dossierId == null) {
            log.warn("BPMN: dossierId est nul dans le contexte du workflow.");
            execution.setVariable("score", 50);
            execution.setVariable("riskClass", "FAIBLE");
            return;
        }

        IScoringService scoringService = context.getBean(IScoringService.class);
        try {
            ScoringResponseDto response = scoringService.computeAndSaveScore(dossierId);
            execution.setVariable("score", response.getScore().intValue());
            execution.setVariable("riskClass", response.getClasse_risque());
            log.info("BPMN: Score calculé avec succès: {} (Classe: {})", response.getScore(), response.getClasse_risque());
        } catch (Exception e) {
            log.error("BPMN: Erreur de scoring automatique, repli sur FAIBLE: {}", e.getMessage());
            execution.setVariable("score", 50);
            execution.setVariable("riskClass", "FAIBLE");
        }
    }
}
