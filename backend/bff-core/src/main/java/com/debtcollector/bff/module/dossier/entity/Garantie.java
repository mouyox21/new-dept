package com.debtcollector.bff.module.dossier.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "garantie", schema = "dossier_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Garantie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @Column(name = "type_garantie", nullable = false, length = 50)
    private String typeGarantie;

    @Column(name = "description")
    private String description;

    @Column(name = "montant", nullable = false, precision = 15, scale = 2)
    private BigDecimal montant;

    @Column(name = "date_constitution")
    private LocalDate dateConstitution;

    @Column(name = "date_expiration")
    private LocalDate dateExpiration;

    @Column(name = "statut", length = 30)
    @Builder.Default
    private String statut = "ACTIVE";

    @Column(name = "mainlevee")
    @Builder.Default
    private Boolean mainlevee = false;

    @Column(name = "date_mainlevee")
    private LocalDate dateMainlevee;

    @Column(name = "valeur_estimee", nullable = false, precision = 15, scale = 2)
    private BigDecimal valeurEstimee;

    @Column(name = "valeur_realisable", precision = 15, scale = 2)
    private BigDecimal valeurRealisable;
}
