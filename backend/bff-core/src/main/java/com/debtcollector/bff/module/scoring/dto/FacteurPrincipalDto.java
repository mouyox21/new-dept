package com.debtcollector.bff.module.scoring.dto;

import lombok.Data;

@Data
public class FacteurPrincipalDto {
    private String feature;
    private String feature_label;
    private Double impact;
    private Object valeur;
    private String direction;
}
