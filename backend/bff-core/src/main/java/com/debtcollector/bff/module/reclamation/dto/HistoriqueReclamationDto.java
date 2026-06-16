package com.debtcollector.bff.module.reclamation.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HistoriqueReclamationDto {
    private Long id;
    private Long reclamationId;
    private String statutPrecedent;
    private String statutNouveau;
    private String modifiePar;
    private LocalDateTime modifieLe;
    private String commentaireAction;
}
