package com.debtcollector.bff.module.dossier.controller;

import com.debtcollector.bff.module.dossier.dto.DossierCreateDto;
import com.debtcollector.bff.module.dossier.dto.DossierDto;
import com.debtcollector.bff.module.dossier.dto.PieceJointeDto;
import com.debtcollector.bff.module.dossier.service.IDossierService;
import com.debtcollector.bff.shared.audit.AuditLog;
import com.debtcollector.bff.shared.dto.ApiResponse;
import com.debtcollector.bff.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/dossiers")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Dossiers", description = "Gestion des dossiers de recouvrement")
public class DossierController {

    private final IDossierService dossierService;

    @GetMapping
    @Operation(summary = "Lister les dossiers avec pagination et filtres multicritères")
    public ApiResponse<PageResponse<DossierDto>> getDossiers(
            @RequestParam(required = false) String segment,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) Integer maxScore,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFin,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "dateEntree") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        log.info("Récupération de la liste filtrée des dossiers");
        Sort sort = direction.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<DossierDto> result = dossierService.getDossiers(
                segment, statut, minScore, maxScore, agentId, search, dateDebut, dateFin, pageable
        );
        return ApiResponse.success(new PageResponse<>(result), "Dossiers récupérés avec succès");
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un dossier par son ID")
    public ApiResponse<DossierDto> getDossierById(@PathVariable Long id) {
        log.info("Récupération des détails pour le dossier ID {}", id);
        DossierDto dto = dossierService.getDossierById(id);
        return ApiResponse.success(dto, "Dossier trouvé");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un nouveau dossier")
    public ApiResponse<DossierDto> createDossier(@RequestBody DossierCreateDto dto) {
        log.info("Création d'un nouveau dossier");
        DossierDto created = dossierService.createDossier(dto);
        return ApiResponse.success(created, "Dossier créé avec succès");
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un dossier existant")
    public ApiResponse<DossierDto> updateDossier(@PathVariable Long id, @RequestBody DossierDto dto) {
        log.info("Modification du dossier ID {}", id);
        DossierDto updated = dossierService.updateDossier(id, dto);
        return ApiResponse.success(updated, "Dossier mis à jour");
    }

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'un dossier")
    public ApiResponse<DossierDto> changeStatut(@PathVariable Long id, @RequestParam String statut) {
        log.info("Mise à jour du statut pour le dossier ID {}", id);
        DossierDto updated = dossierService.changeStatut(id, statut);
        return ApiResponse.success(updated, "Statut modifié");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer définitivement un dossier (ADMIN)")
    public ApiResponse<Void> deleteDossier(@PathVariable Long id) {
        log.info("Suppression du dossier ID {} par un administrateur", id);
        dossierService.deleteDossier(id);
        return ApiResponse.success(null, "Dossier supprimé");
    }

    @GetMapping("/{id}/historique")
    @Operation(summary = "Visualiser l'historique d'audit du dossier")
    public ApiResponse<List<AuditLog>> getDossierAuditHistory(@PathVariable Long id) {
        log.info("Récupération de l'historique d'audit du dossier ID {}", id);
        List<AuditLog> history = dossierService.getDossierAuditHistory(id);
        return ApiResponse.success(history, "Audit log récupéré");
    }

    @PostMapping("/{id}/documents")
    @Operation(summary = "Uploader un document justificatif")
    public ApiResponse<PieceJointeDto> uploadDocument(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        log.info("Upload de pièce jointe pour le dossier ID {}", id);
        PieceJointeDto dto = dossierService.uploadPieceJointe(id, file);
        return ApiResponse.success(dto, "Fichier enregistré");
    }

    @GetMapping("/documents/{docId}")
    @Operation(summary = "Télécharger un document justificatif")
    public ResponseEntity<InputStreamResource> downloadDocument(@PathVariable Long docId) {
        log.info("Téléchargement de la pièce jointe ID {}", docId);
        InputStream stream = dossierService.downloadPieceJointe(docId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .headers(headers)
                .body(new InputStreamResource(stream));
    }

    @DeleteMapping("/documents/{docId}")
    @Operation(summary = "Supprimer un document justificatif")
    public ApiResponse<Void> deleteDocument(@PathVariable Long docId) {
        log.info("Suppression de la pièce jointe ID {}", docId);
        dossierService.deletePieceJointe(docId);
        return ApiResponse.success(null, "Fichier supprimé");
    }
}
