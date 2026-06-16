package com.debtcollector.bff.module.dossier.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class GarantieDto {
    private Long id;
    private String typeGarantie;
    private String description;
    private BigDecimal montant;
    private LocalDate dateConstitution;
    private LocalDate dateExpiration;
    private String statut;
    private Boolean mainlevee;
    private LocalDate dateMainlevee;
    private BigDecimal valeurRealisable;
}
