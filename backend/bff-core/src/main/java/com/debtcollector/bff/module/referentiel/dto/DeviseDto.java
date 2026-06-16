package com.debtcollector.bff.module.referentiel.dto;

import lombok.Data;

@Data
public class DeviseDto {
    private Long id;
    private String code;
    private String libelle;
    private String symbole;
}
