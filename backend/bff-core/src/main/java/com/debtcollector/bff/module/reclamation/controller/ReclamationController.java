package com.debtcollector.bff.module.reclamation.controller;

import com.debtcollector.bff.module.reclamation.dto.CommentaireReclamationDto;
import com.debtcollector.bff.module.reclamation.dto.NotificationDto;
import com.debtcollector.bff.module.reclamation.dto.ReclamationDto;
import com.debtcollector.bff.module.reclamation.service.IReclamationService;
import com.debtcollector.bff.shared.dto.ApiResponse;
import com.debtcollector.bff.shared.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Reclamations & Notifications", description = "Gestion des litiges et notifications en temps réel")
public class ReclamationController {

    private final IReclamationService reclamationService;

    @PostMapping("/reclamations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ouvrir une nouvelle réclamation/litige sur un dossier")
    public ApiResponse<ReclamationDto> createReclamation(@RequestBody ReclamationDto dto) {
        log.info("Création d'une nouvelle réclamation");
        ReclamationDto created = reclamationService.createReclamation(dto);
        return ApiResponse.success(created, "Réclamation ouverte avec succès");
    }

    @GetMapping("/reclamations/{id}")
    @Operation(summary = "Détails d'une réclamation")
    public ApiResponse<ReclamationDto> getReclamationById(@PathVariable Long id) {
        log.info("Récupération de la réclamation ID {}", id);
        ReclamationDto rec = reclamationService.getReclamationById(id);
        return ApiResponse.success(rec, "Réclamation récupérée");
    }

    @GetMapping("/dossiers/{dossierId}/reclamations")
    @Operation(summary = "Lister toutes les réclamations liées à un dossier")
    public ApiResponse<List<ReclamationDto>> getReclamationsByDossier(@PathVariable Long dossierId) {
        log.info("Récupération des réclamations pour le dossier {}", dossierId);
        List<ReclamationDto> list = reclamationService.getReclamationsByDossier(dossierId);
        return ApiResponse.success(list, "Réclamations du dossier récupérées");
    }

    @PatchMapping("/reclamations/{id}/statut")
    @Operation(summary = "Modifier le statut d'une réclamation")
    public ApiResponse<ReclamationDto> updateStatut(
            @PathVariable Long id,
            @RequestParam String statut,
            @RequestParam(required = false, defaultValue = "") String commentaire) {
        log.info("Modification du statut de la réclamation ID {}", id);
        ReclamationDto updated = reclamationService.updateStatut(id, statut, commentaire);
        return ApiResponse.success(updated, "Statut de la réclamation mis à jour");
    }

    @PostMapping("/reclamations/{id}/commentaires")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un commentaire à une réclamation")
    public ApiResponse<CommentaireReclamationDto> addCommentaire(
            @PathVariable Long id,
            @RequestBody String message) {
        log.info("Ajout d'un commentaire sur la réclamation ID {}", id);
        CommentaireReclamationDto comment = reclamationService.addCommentaire(id, message);
        return ApiResponse.success(comment, "Commentaire ajouté");
    }

    @GetMapping("/notifications")
    @Operation(summary = "Récupérer toutes les notifications de l'utilisateur connecté")
    public ApiResponse<List<NotificationDto>> getMyNotifications() {
        String username = SecurityUtils.getCurrentUserUsername();
        log.info("Récupération des notifications pour l'utilisateur {}", username);
        List<NotificationDto> notifications = reclamationService.getNotificationsForUser(username);
        return ApiResponse.success(notifications, "Notifications récupérées avec succès");
    }

    @PatchMapping("/notifications/{id}/read")
    @Operation(summary = "Marquer une notification comme lue")
    public ApiResponse<Void> markNotificationAsRead(@PathVariable Long id) {
        log.info("Marquer la notification ID {} comme lue", id);
        reclamationService.markNotificationAsRead(id);
        return ApiResponse.success(null, "Notification marquée comme lue");
    }
}
