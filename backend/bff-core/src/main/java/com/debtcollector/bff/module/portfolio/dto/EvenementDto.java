package com.debtcollector.bff.module.portfolio.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EvenementDto {
    private Long id;
    private Long dossierId;
    private String typeEvenement; // APPEL, VISITE, COURRIER, SMS, AUDIENCE_TRIBUNAL
    private LocalDateTime dateEvenement;
    private String creePar;
    private String description;
    private String statutAction; // PLANIFIE, REALISE, ANNULE, ECHOUE
    private String resultat;
    private LocalDateTime dateProchaineAction;
}
