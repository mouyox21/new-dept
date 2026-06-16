package com.debtcollector.bff.module.scoring.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoringRequestDto {
    private Long dossier_id;
    private Double solde;
    private Double montant_provision;
    private Double montant_initial;
    private Double taux_interet;
    private Integer nombre_echeances;
    private Integer echeances_impayees;
    private Integer delai_premier_impaye_jours;
    private Integer nombre_contacts_precedents;
    private Integer nombre_promesses_non_tenues;
    private Double valeur_garanties;
    private String type_garantie_principale;
    private String type_personne;
    private Integer anciennete_client_jours;
    private Integer nombre_reclamations;
    private String segment_code;
}
