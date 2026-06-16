package com.debtcollector.bff.module.reclamation.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReclamationDto {
    private Long id;
    private Long dossierId;
    private String dossierNumero;
    private String numeroReclamation;
    private String objet;
    private String description;
    private String statut;
    private String priorite;
    private LocalDateTime dateCreation;
    private LocalDateTime dateResolution;
    private String cloturePar;
    private List<CommentaireReclamationDto> commentaires;
    private List<HistoriqueReclamationDto> historiques;
}
