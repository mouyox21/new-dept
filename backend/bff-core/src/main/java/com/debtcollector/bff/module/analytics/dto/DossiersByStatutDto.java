package com.debtcollector.bff.module.analytics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DossiersByStatutDto implements Serializable {
    private static final long serialVersionUID = 1L;
    private String statut;
    private Long count;
    private Double totalSolde;
}
