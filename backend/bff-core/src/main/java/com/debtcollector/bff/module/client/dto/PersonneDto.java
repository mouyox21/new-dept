package com.debtcollector.bff.module.client.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class PersonneDto {
    private Long id;
    private String reference;
    private String email;
    private String telephone;
    private String adresse;
    private String typePersonne; // "PHYSIQUE" or "MORALE"
    private Long typeClienteleId;
    private String typeClienteleLibelle;

    // fields for PersonnePhysique
    private String nom;
    private String prenom;
    private String cin;
    private LocalDate dateNaissance;
    private String profession;

    // fields for PersonneMorale
    private String raisonSociale;
    private String rc;
    private String nif;
    private String ice;
    private String nomContact;
    private String telephoneContact;
}
