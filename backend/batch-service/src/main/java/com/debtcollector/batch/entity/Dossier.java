package com.debtcollector.batch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dossier", schema = "dossier_mgmt")
@Data
public class Dossier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "personne_id", nullable = false)
    private Personne client;

    @Column(nullable = false, length = 30)
    private String statut;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "segment_id")
    private Segment segment;

    @Column(name = "solde", nullable = false, precision = 15, scale = 2)
    private BigDecimal solde;

    @Column(name = "montant_initial", precision = 15, scale = 2)
    private BigDecimal montantInitial;

    @Column(name = "score")
    private BigDecimal score;

    @Column(name = "classe_risque", length = 20)
    private String riskClass;

    @Column(name = "workflow_sla_deadline")
    private LocalDateTime workflowSlaDeadline;

    @Column(name = "workflow_sla_breach")
    private Boolean workflowSlaBreach = false;

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<Credit> credits = new ArrayList<>();
}
