package com.debtcollector.bff.module.scoring.controller;

import com.debtcollector.bff.module.scoring.dto.ScoringResponseDto;
import com.debtcollector.bff.module.scoring.entity.HistoriqueScore;
import com.debtcollector.bff.module.scoring.service.IScoringService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scoring")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Scoring", description = "Endpoints de scoring prédictif des dossiers")
public class ScoringController {

    private final IScoringService scoringService;

    @PostMapping("/dossiers/{id}/evaluer")
    @Operation(summary = "Évaluer ou réévaluer le score d'un dossier")
    public ApiResponse<ScoringResponseDto> evaluateDossier(@PathVariable Long id) {
        log.info("Lancement manuel de l'évaluation de scoring pour le dossier ID {}", id);
        ScoringResponseDto result = scoringService.computeAndSaveScore(id);
        return ApiResponse.success(result, "Évaluation de scoring réalisée avec succès");
    }

    @GetMapping("/dossiers/{id}/historique")
    @Operation(summary = "Récupérer l'historique des scores calculés pour un dossier")
    public ApiResponse<List<HistoriqueScore>> getScoreHistory(@PathVariable Long id) {
        log.info("Récupération de l'historique de scoring pour le dossier ID {}", id);
        List<HistoriqueScore> history = scoringService.getScoreHistory(id);
        return ApiResponse.success(history, "Historique de scoring récupéré avec succès");
    }
}
