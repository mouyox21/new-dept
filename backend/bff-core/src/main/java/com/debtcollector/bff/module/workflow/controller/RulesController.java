package com.debtcollector.bff.module.workflow.controller;

import com.debtcollector.bff.module.workflow.rules.SegmentationFact;
import com.debtcollector.bff.module.workflow.service.IRulesService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Moteur de Règles Drools", description = "Endpoints d'évaluation de la segmentation et priorité (Drools DRL)")
public class RulesController {

    private final IRulesService rulesService;

    @PostMapping("/evaluate")
    @Operation(summary = "Évaluer les règles de segmentation et priorité pour un profil client")
    public ApiResponse<SegmentationFact> evaluateRules(@RequestBody SegmentationFact fact) {
        log.info("Appel de l'évaluation des règles Drools");
        SegmentationFact result = rulesService.evaluateSegmentation(fact);
        return ApiResponse.success(result, "Règles Drools exécutées avec succès");
    }
}
