package com.debtcollector.bff.module.dossier.dto;

import lombok.Data;

import java.util.List;

@Data
public class DossierCreateDto {
    private String numeroDossier;
    private String clientReference;
    private String clientTypePersonne; // "PHYSIQUE" or "MORALE"
    private String clientNom;
    private String clientPrenom;
    private String clientCin;
    private String clientRaisonSociale;
    private String clientRc;
    private String clientEmail;
    private String clientTelephone;
    private String clientAdresse;
    private String typeClienteleCode;
    private List<CreditDto> credits;
    private List<GarantieDto> garanties;
}
