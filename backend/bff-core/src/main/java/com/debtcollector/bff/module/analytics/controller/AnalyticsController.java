package com.debtcollector.bff.module.analytics.controller;

import com.debtcollector.bff.module.analytics.dto.AgentPerformanceDto;
import com.debtcollector.bff.module.analytics.dto.DossiersByStatutDto;
import com.debtcollector.bff.module.analytics.dto.GlobalKpisDto;
import com.debtcollector.bff.module.analytics.service.IAnalyticsService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Analytics & KPIs", description = "Endpoints de reporting et indicateurs de performance clés")
public class AnalyticsController {

    private final IAnalyticsService analyticsService;

    @GetMapping("/kpis")
    @Operation(summary = "Indicateurs clés globaux (encours, recouvrement, volume)")
    public ApiResponse<GlobalKpisDto> getGlobalKpis() {
        log.info("Appel de récupération des KPIs globaux");
        GlobalKpisDto kpis = analyticsService.getGlobalKpis();
        return ApiResponse.success(kpis, "KPIs globaux récupérés avec succès");
    }

    @GetMapping("/distribution")
    @Operation(summary = "Distribution des encours et volumes par statut de dossier")
    public ApiResponse<List<DossiersByStatutDto>> getDistribution() {
        log.info("Appel de distribution par statut");
        List<DossiersByStatutDto> list = analyticsService.getDossiersDistributionByStatut();
        return ApiResponse.success(list, "Distribution par statut récupérée avec succès");
    }

    @GetMapping("/agents")
    @Operation(summary = "Indicateurs de performance des agents (charge, recouvrement)")
    public ApiResponse<List<AgentPerformanceDto>> getAgentsPerformance() {
        log.info("Appel de performance des agents");
        List<AgentPerformanceDto> perf = analyticsService.getAgentsPerformance();
        return ApiResponse.success(perf, "Performance des agents récupérée avec succès");
    }

    @PostMapping("/refresh")
    @PreAuthorize("hasRole('SUPERVISEUR') or hasRole('ADMIN')")
    @Operation(summary = "Invalider les caches analytiques Redis (SUPERVISEUR/ADMIN)")
    public ApiResponse<Void> refreshCache() {
        log.info("Demande manuelle de rafraîchissement des caches analytiques");
        analyticsService.evictAnalyticsCache();
        return ApiResponse.success(null, "Cache analytique invalidé avec succès");
    }
}
