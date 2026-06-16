package com.debtcollector.bff.module.portfolio.controller;

import com.debtcollector.bff.module.portfolio.dto.*;
import com.debtcollector.bff.module.portfolio.service.IPortfolioService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Portfolio", description = "Gestion des portefeuilles agents et des événements de recouvrement")
public class PortfolioController {

    private final IPortfolioService portfolioService;

    @GetMapping("/agents")
    @Operation(summary = "Lister tous les agents de recouvrement")
    public ApiResponse<List<AgentDto>> getAllAgents() {
        log.info("Récupération de la liste des agents");
        List<AgentDto> agents = portfolioService.getAllAgents();
        return ApiResponse.success(agents, "Agents récupérés avec succès");
    }

    @PostMapping("/agents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Créer un nouvel agent (ADMIN)")
    public ApiResponse<AgentDto> createAgent(@RequestBody AgentDto dto) {
        log.info("Création d'un nouvel agent par l'administrateur");
        AgentDto created = portfolioService.createAgent(dto);
        return ApiResponse.success(created, "Agent créé avec succès");
    }

    @GetMapping("/agents/{id}/portfolio")
    @Operation(summary = "Récupérer le portefeuille d'un agent")
    public ApiResponse<PortfolioDto> getPortfolioByAgent(@PathVariable Long id) {
        log.info("Récupération du portefeuille pour l'agent ID {}", id);
        PortfolioDto portfolio = portfolioService.getPortfolioByAgent(id);
        return ApiResponse.success(portfolio, "Portefeuille récupéré avec succès");
    }

    @PostMapping("/agents/{id}/assign")
    @PreAuthorize("hasRole('SUPERVISEUR') or hasRole('ADMIN')")
    @Operation(summary = "Assigner des dossiers à un agent (SUPERVISEUR/ADMIN)")
    public ApiResponse<PortfolioDto> assignDossiers(
            @PathVariable Long id,
            @RequestBody List<Long> dossierIds) {
        log.info("Assignation de dossiers à l'agent ID {}", id);
        PortfolioDto updated = portfolioService.assignDossiersToAgent(id, dossierIds);
        return ApiResponse.success(updated, "Dossiers assignés avec succès");
    }

    @GetMapping("/dossiers/{dossierId}/evenements")
    @Operation(summary = "Lister les événements/actions d'un dossier")
    public ApiResponse<List<EvenementDto>> getEvenementsByDossier(@PathVariable Long dossierId) {
        log.info("Récupération des événements pour le dossier ID {}", dossierId);
        List<EvenementDto> events = portfolioService.getEvenementsByDossier(dossierId);
        return ApiResponse.success(events, "Événements récupérés avec succès");
    }

    @PostMapping("/dossiers/{dossierId}/evenements")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enregistrer un nouvel événement/action sur un dossier")
    public ApiResponse<EvenementDto> logEvenement(
            @PathVariable Long dossierId,
            @RequestBody EvenementDto dto) {
        log.info("Enregistrement d'un événement pour le dossier ID {}", dossierId);
        dto.setDossierId(dossierId);
        EvenementDto saved = portfolioService.createEvenement(dto);
        return ApiResponse.success(saved, "Événement enregistré avec succès");
    }
}
