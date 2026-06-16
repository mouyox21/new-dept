package com.debtcollector.bff.module.scoring.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ScoringResponseDto {
    private Long dossier_id;
    private Double score;
    private Double probabilite_recouvrement;
    private String classe_risque;
    private String recommandation;
    private String recommandation_detail;
    private List<FacteurPrincipalDto> facteurs_principaux;
    private Double confiance;
    private String modele_version;
    private LocalDateTime scored_at;
}
