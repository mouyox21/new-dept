package com.debtcollector.bff.module.client.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "personne_morale", schema = "client_mgmt")
@PrimaryKeyJoinColumn(name = "id")
@DiscriminatorValue("MORALE")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class PersonneMorale extends Personne {

    @Column(name = "raison_sociale", nullable = false, length = 100)
    private String raisonSociale;

    @Column(nullable = false, unique = true, length = 50)
    private String rc;

    @Column(length = 50)
    private String nif;

    @Column(length = 50)
    private String ice;

    @Column(name = "nom_contact", length = 100)
    private String nomContact;

    @Column(name = "telephone_contact", length = 20)
    private String telephoneContact;
}
