package com.debtcollector.bff.module.reclamation.service;

import com.debtcollector.bff.module.reclamation.dto.CommentaireReclamationDto;
import com.debtcollector.bff.module.reclamation.dto.NotificationDto;
import com.debtcollector.bff.module.reclamation.dto.ReclamationDto;

import java.util.List;

public interface IReclamationService {
    ReclamationDto createReclamation(ReclamationDto dto);
    ReclamationDto getReclamationById(Long id);
    List<ReclamationDto> getReclamationsByDossier(Long dossierId);
    ReclamationDto updateStatut(Long id, String newStatut, String commentaire);
    CommentaireReclamationDto addCommentaire(Long reclamationId, String message);
    List<NotificationDto> getNotificationsForUser(String username);
    void markNotificationAsRead(Long notificationId);
    void sendNotification(String username, String message);
}
