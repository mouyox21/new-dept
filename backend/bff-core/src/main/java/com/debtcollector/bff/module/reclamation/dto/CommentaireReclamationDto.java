package com.debtcollector.bff.module.reclamation.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentaireReclamationDto {
    private Long id;
    private Long reclamationId;
    private String auteur;
    private String message;
    private LocalDateTime creeLe;
}
