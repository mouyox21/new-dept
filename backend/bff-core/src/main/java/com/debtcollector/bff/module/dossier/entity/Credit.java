package com.debtcollector.bff.module.dossier.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "credit", schema = "dossier_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Credit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @Column(name = "numero_contrat", nullable = false, unique = true, length = 50)
    private String numeroContrat;

    @Column(name = "montant_finance", nullable = false, precision = 15, scale = 2)
    private BigDecimal montantFinance;

    @Column(name = "solde_debiteur", nullable = false, precision = 15, scale = 2)
    private BigDecimal soldeDebiteur = BigDecimal.ZERO;

    @Column(name = "taux_interet", precision = 5, scale = 2)
    private BigDecimal tauxInteret;

    @Column(name = "duree_mois")
    private Integer dureeMois;

    @Column(name = "nombre_echeances")
    private Integer nombreEcheances;

    @Column(name = "echeances_impayees")
    private Integer echeancesImpayees = 0;

    @Column(name = "delai_premier_impaye_jours")
    private Integer delaiPremierImpayeJours = 0;

    @Column(name = "montant_echeance", precision = 15, scale = 2)
    private BigDecimal montantEcheance;

    @Column(name = "date_octroi")
    private LocalDate dateOctroi;

    @Column(name = "date_premiere_echeance")
    private LocalDate datePremiereEcheance;

    @Column(name = "date_echeance_finale")
    private LocalDate dateEcheanceFinale;

    @Column(name = "type_credit", length = 50)
    private String typeCredit;

    @Column(name = "statut", length = 30)
    private String statut = "ACTIF";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "devise_id")
    private com.debtcollector.bff.module.referentiel.entity.Devise devise;

    public BigDecimal getMontantInitial() {
        return montantFinance;
    }

    public Integer getEcheanceImpayee() {
        return echeancesImpayees;
    }

    public Integer getNombreJoursRetard() {
        return delaiPremierImpayeJours;
    }
}
