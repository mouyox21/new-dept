package com.debtcollector.bff.module.referentiel.dto;

import lombok.Data;

@Data
public class AgenceDto {
    private Long id;
    private String code;
    private String libelle;
    private Long entiteId;
    private String entiteLibelle;
}
