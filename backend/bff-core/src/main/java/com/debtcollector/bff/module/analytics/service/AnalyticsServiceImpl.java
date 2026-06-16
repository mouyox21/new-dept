package com.debtcollector.bff.module.analytics.service;

import com.debtcollector.bff.module.analytics.dto.AgentPerformanceDto;
import com.debtcollector.bff.module.analytics.dto.DossiersByStatutDto;
import com.debtcollector.bff.module.analytics.dto.GlobalKpisDto;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AnalyticsServiceImpl implements IAnalyticsService {

    private final EntityManager entityManager;

    @Override
    @Cacheable(value = "analytics", key = "'globalKpis'")
    public GlobalKpisDto getGlobalKpis() {
        log.info("Calcul des KPIs globaux depuis la base de données...");

        Number totalOutstanding = (Number) entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(d.solde), 0) FROM dossier_mgmt.dossier d"
        ).getSingleResult();

        Number totalInitial = (Number) entityManager.createNativeQuery(
                "SELECT COALESCE(SUM(d.montant_initial), 0) FROM dossier_mgmt.dossier d"
        ).getSingleResult();

        Number activeCount = (Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM dossier_mgmt.dossier d WHERE d.statut NOT IN ('CLOTURE', 'RESOLU')"
        ).getSingleResult();

        Number resolvedCount = (Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM dossier_mgmt.dossier d WHERE d.statut IN ('CLOTURE', 'RESOLU')"
        ).getSingleResult();

        double outstanding = totalOutstanding.doubleValue();
        double initial = totalInitial.doubleValue();
        double recovered = Math.max(0.0, initial - outstanding);
        double rate = initial > 0 ? (recovered / initial) * 100 : 0.0;

        return GlobalKpisDto.builder()
                .totalOutstanding(outstanding)
                .totalInitial(initial)
                .recoveredAmount(recovered)
                .recoveryRate(rate)
                .activeDossiersCount(activeCount.longValue())
                .resolvedDossiersCount(resolvedCount.longValue())
                .build();
    }

    @Override
    @Cacheable(value = "analytics", key = "'statutDistribution'")
    public List<DossiersByStatutDto> getDossiersDistributionByStatut() {
        log.info("Calcul de la distribution des dossiers par statut...");

        List<Object[]> rows = entityManager.createNativeQuery(
                "SELECT d.statut, COUNT(d.id), COALESCE(SUM(d.solde), 0) " +
                        "FROM dossier_mgmt.dossier d " +
                        "GROUP BY d.statut"
        ).getResultList();

        List<DossiersByStatutDto> list = new ArrayList<>();
        for (Object[] r : rows) {
            list.add(DossiersByStatutDto.builder()
                    .statut((String) r[0])
                    .count(((Number) r[1]).longValue())
                    .totalSolde(((Number) r[2]).doubleValue())
                    .build());
        }
        return list;
    }

    @Override
    @Cacheable(value = "analytics", key = "'agentPerformance'")
    public List<AgentPerformanceDto> getAgentsPerformance() {
        log.info("Calcul des performances des agents...");

        List<Object[]> rows = entityManager.createNativeQuery(
                "SELECT a.id, a.nom, a.prenom, COALESCE(COUNT(d.id), 0) as charge_travail, " +
                        "COALESCE(SUM(d.montant_initial), 0) as initial, " +
                        "COALESCE(SUM(d.solde), 0) as solde " +
                        "FROM ops_mgmt.agent a " +
                        "LEFT JOIN ops_mgmt.portfolio p ON p.agent_id = a.id AND p.statut_affectation = 'ACTIF' " +
                        "LEFT JOIN dossier_mgmt.dossier d ON d.id = p.dossier_id " +
                        "GROUP BY a.id, a.nom, a.prenom"
        ).getResultList();

        List<AgentPerformanceDto> list = new ArrayList<>();
        for (Object[] r : rows) {
            double initial = ((Number) r[4]).doubleValue();
            double outstanding = ((Number) r[5]).doubleValue();
            double recovered = Math.max(0.0, initial - outstanding);
            double rate = initial > 0 ? (recovered / initial) * 100 : 0.0;

            list.add(AgentPerformanceDto.builder()
                    .agentId(((Number) r[0]).longValue())
                    .agentName(r[2] + " " + r[1])
                    .assignedDossiers(((Number) r[3]).longValue())
                    .totalInitial(initial)
                    .totalOutstanding(outstanding)
                    .recoveredAmount(recovered)
                    .recoveryRate(rate)
                    .build());
        }
        return list;
    }

    @Override
    @CacheEvict(value = "analytics", allEntries = true)
    public void evictAnalyticsCache() {
        log.info("Invalidation complète du cache analytique.");
    }
}
