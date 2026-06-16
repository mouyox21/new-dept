package com.debtcollector.bff.module.referentiel.controller;

import com.debtcollector.bff.module.referentiel.dto.AgenceDto;
import com.debtcollector.bff.module.referentiel.dto.DeviseDto;
import com.debtcollector.bff.module.referentiel.dto.EntiteDto;
import com.debtcollector.bff.module.referentiel.dto.TypeClienteleDto;
import com.debtcollector.bff.module.referentiel.dto.SegmentDto;
import com.debtcollector.bff.module.referentiel.service.IReferentielService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/referentiel")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Référentiel", description = "Endpoints pour récupérer les données de référence (Entités, Agences, Devises, Types de clientèle)")
public class ReferentielController {

    private final IReferentielService referentielService;

    @GetMapping("/entites")
    @Operation(summary = "Récupérer toutes les entités bancaires")
    public ApiResponse<List<EntiteDto>> getAllEntites() {
        log.info("Récupération de la liste des entités bancaires");
        List<EntiteDto> entites = referentielService.getAllEntites();
        return ApiResponse.success(entites, "Entités récupérées avec succès");
    }

    @GetMapping("/agences")
    @Operation(summary = "Récupérer toutes les agences")
    public ApiResponse<List<AgenceDto>> getAllAgences() {
        log.info("Récupération de la liste des agences");
        List<AgenceDto> agences = referentielService.getAllAgences();
        return ApiResponse.success(agences, "Agences récupérées avec succès");
    }

    @GetMapping("/devises")
    @Operation(summary = "Récupérer toutes les devises")
    public ApiResponse<List<DeviseDto>> getAllDevises() {
        log.info("Récupération de la liste des devises");
        List<DeviseDto> devises = referentielService.getAllDevises();
        return ApiResponse.success(devises, "Devises récupérées avec succès");
    }

    @GetMapping("/types-clientele")
    @Operation(summary = "Récupérer tous les types de clientèle")
    public ApiResponse<List<TypeClienteleDto>> getAllTypeClienteles() {
        log.info("Récupération de la liste des types de clientèle");
        List<TypeClienteleDto> types = referentielService.getAllTypeClienteles();
        return ApiResponse.success(types, "Types de clientèle récupérés avec succès");
    }

    @GetMapping("/segments")
    @Operation(summary = "Récupérer tous les segments de clients")
    public ApiResponse<List<SegmentDto>> getAllSegments() {
        log.info("Récupération de la liste des segments");
        List<SegmentDto> segments = referentielService.getAllSegments();
        return ApiResponse.success(segments, "Segments récupérés avec succès");
    }
}
