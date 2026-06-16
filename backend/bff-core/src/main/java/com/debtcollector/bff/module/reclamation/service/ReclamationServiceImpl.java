package com.debtcollector.bff.module.reclamation.service;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import com.debtcollector.bff.module.dossier.repository.DossierRepository;
import com.debtcollector.bff.module.reclamation.dto.CommentaireReclamationDto;
import com.debtcollector.bff.module.reclamation.dto.NotificationDto;
import com.debtcollector.bff.module.reclamation.dto.ReclamationDto;
import com.debtcollector.bff.module.reclamation.entity.CommentaireReclamation;
import com.debtcollector.bff.module.reclamation.entity.HistoriqueReclamation;
import com.debtcollector.bff.module.reclamation.entity.Notification;
import com.debtcollector.bff.module.reclamation.entity.Reclamation;
import com.debtcollector.bff.module.reclamation.repository.CommentaireReclamationRepository;
import com.debtcollector.bff.module.reclamation.repository.HistoriqueReclamationRepository;
import com.debtcollector.bff.module.reclamation.repository.NotificationRepository;
import com.debtcollector.bff.module.reclamation.repository.ReclamationRepository;
import com.debtcollector.bff.shared.exception.ResourceNotFoundException;
import com.debtcollector.bff.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ReclamationServiceImpl implements IReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final CommentaireReclamationRepository commentaireRepository;
    private final HistoriqueReclamationRepository historiqueRepository;
    private final NotificationRepository notificationRepository;
    private final DossierRepository dossierRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ModelMapper modelMapper;

    @Override
    public ReclamationDto createReclamation(ReclamationDto dto) {
        log.info("Création d'une réclamation pour le dossier ID {}", dto.getDossierId());
        
        Dossier dossier = dossierRepository.findById(dto.getDossierId())
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable"));

        Reclamation rec = new Reclamation();
        rec.setDossier(dossier);
        rec.setNumeroReclamation("REC-" + System.currentTimeMillis());
        rec.setObjet(dto.getObjet());
        rec.setDescription(dto.getDescription());
        rec.setStatut("OUVERT");
        rec.setPriorite(dto.getPriorite() != null ? dto.getPriorite() : "MOYENNE");

        Reclamation saved = reclamationRepository.save(rec);
        
        // Auto-log initial history
        HistoriqueReclamation hist = HistoriqueReclamation.builder()
                .reclamation(saved)
                .statutPrecedent(null)
                .statutNouveau("OUVERT")
                .modifiePar(SecurityUtils.getCurrentUserUsername())
                .commentaireAction("Création de la réclamation")
                .build();
        historiqueRepository.save(hist);

        // Notify manager/agent
        if (dossier.getAgent() != null) {
            sendNotification(dossier.getAgent().getUsername(), 
                "Nouvelle réclamation " + saved.getNumeroReclamation() + " ouverte sur le dossier " + dossier.getNumeroDossier());
        }

        return modelMapper.map(saved, ReclamationDto.class);
    }

    @Override
    @Transactional(readOnly = true)
    public ReclamationDto getReclamationById(Long id) {
        Reclamation rec = reclamationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation introuvable"));
        return modelMapper.map(rec, ReclamationDto.class);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReclamationDto> getReclamationsByDossier(Long dossierId) {
        return reclamationRepository.findByDossierId(dossierId).stream()
                .map(r -> modelMapper.map(r, ReclamationDto.class))
                .toList();
    }

    @Override
    public ReclamationDto updateStatut(Long id, String newStatut, String commentaire) {
        Reclamation rec = reclamationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation introuvable"));
        
        String previousStatut = rec.getStatut();
        rec.setStatut(newStatut);
        
        if ("RESOLU".equalsIgnoreCase(newStatut) || "REJETE".equalsIgnoreCase(newStatut)) {
            rec.setDateResolution(LocalDateTime.now());
            rec.setCloturePar(SecurityUtils.getCurrentUserUsername());
        }

        Reclamation saved = reclamationRepository.save(rec);

        HistoriqueReclamation hist = HistoriqueReclamation.builder()
                .reclamation(saved)
                .statutPrecedent(previousStatut)
                .statutNouveau(newStatut)
                .modifiePar(SecurityUtils.getCurrentUserUsername())
                .commentaireAction(commentaire)
                .build();
        historiqueRepository.save(hist);

        // Notify client supervisor/agent
        if (saved.getDossier().getAgent() != null) {
            sendNotification(saved.getDossier().getAgent().getUsername(), 
                "La réclamation " + saved.getNumeroReclamation() + " est passée de " + previousStatut + " à " + newStatut);
        }

        return modelMapper.map(saved, ReclamationDto.class);
    }

    @Override
    public CommentaireReclamationDto addCommentaire(Long reclamationId, String message) {
        Reclamation rec = reclamationRepository.findById(reclamationId)
                .orElseThrow(() -> new ResourceNotFoundException("Réclamation introuvable"));

        CommentaireReclamation comment = new CommentaireReclamation();
        comment.setReclamation(rec);
        comment.setAuteur(SecurityUtils.getCurrentUserUsername());
        comment.setMessage(message);

        CommentaireReclamation saved = commentaireRepository.save(comment);
        return modelMapper.map(saved, CommentaireReclamationDto.class);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDto> getNotificationsForUser(String username) {
        return notificationRepository.findByUsernameOrderByEnvoyeLeDesc(username).stream()
                .map(n -> modelMapper.map(n, NotificationDto.class))
                .toList();
    }

    @Override
    public void markNotificationAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification introuvable"));
        notification.setLu(true);
        notificationRepository.save(notification);
    }

    @Override
    public void sendNotification(String username, String message) {
        log.info("Envoi d'une notification push à: {}", username);
        Notification notif = Notification.builder()
                .username(username)
                .message(message)
                .build();
        Notification saved = notificationRepository.save(notif);

        NotificationDto dto = modelMapper.map(saved, NotificationDto.class);
        
        try {
            messagingTemplate.convertAndSendToUser(username, "/queue/notifications", dto);
        } catch (Exception e) {
            log.warn("L'envoi WebSocket en temps réel a échoué (l'utilisateur est probablement déconnecté): {}", e.getMessage());
        }
    }
}
