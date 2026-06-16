package com.debtcollector.bff.module.workflow.delegate;

import com.debtcollector.bff.module.portfolio.dto.AgentDto;
import com.debtcollector.bff.module.portfolio.service.IPortfolioService;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
@Slf4j
public class AssignAgentDelegate implements JavaDelegate, ApplicationContextAware {

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        context = applicationContext;
    }

    @Override
    public void execute(DelegateExecution execution) {
        Long dossierId = (Long) execution.getVariable("dossierId");
        log.info("BPMN: Exécution du AssignAgentDelegate pour le dossier ID {}", dossierId);

        if (dossierId == null) {
            log.warn("BPMN: dossierId est nul, impossible d'assigner un agent.");
            return;
        }

        IPortfolioService portfolioService = context.getBean(IPortfolioService.class);
        try {
            List<AgentDto> agents = portfolioService.getAllAgents();
            if (agents.isEmpty()) {
                log.warn("BPMN: Aucun agent configuré dans le système pour l'assignation automatique.");
                return;
            }

            AgentDto optimalAgent = agents.stream()
                    .min(Comparator.comparingInt(AgentDto::getChargeTravail))
                    .orElse(agents.get(0));

            log.info("BPMN: Choix de l'agent optimal {} (Charge actuelle: {})",
                    optimalAgent.getUsername(), optimalAgent.getChargeTravail());

            portfolioService.assignDossiersToAgent(optimalAgent.getId(), List.of(dossierId));

            execution.setVariable("assignedAgent", optimalAgent.getUsername());
            execution.setVariable("assignedAgentId", optimalAgent.getId());
        } catch (Exception e) {
            log.error("BPMN: Échec de l'assignation automatique de l'agent: {}", e.getMessage());
        }
    }
}
