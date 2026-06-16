package com.debtcollector.batch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

@Entity
@Table(name = "credit", schema = "dossier_mgmt")
@Data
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

    @Column(name = "echeances_impayees")
    private Integer echeancesImpayees = 0;
}
