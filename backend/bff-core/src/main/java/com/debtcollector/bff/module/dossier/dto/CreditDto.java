package com.debtcollector.bff.module.dossier.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreditDto {
    private Long id;
    private String numeroContrat;
    private BigDecimal montantFinance;
    private BigDecimal tauxInteret;
    private Integer dureeMois;
    private Integer nombreEcheances;
    private Integer echeancesImpayees;
    private BigDecimal montantEcheance;
    private LocalDate dateOctroi;
    private LocalDate datePremiereEcheance;
    private LocalDate dateEcheanceFinale;
    private String typeCredit;
    private String statut;
    private String deviseCode;
}
