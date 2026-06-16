package com.debtcollector.bff.module.dossier.entity;

import com.debtcollector.bff.module.client.entity.Personne;
import com.debtcollector.bff.module.portfolio.entity.Agent;
import com.debtcollector.bff.module.referentiel.entity.Segment;
import com.debtcollector.bff.shared.audit.AuditEntityListener;
import com.debtcollector.bff.shared.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dossier", schema = "dossier_mgmt")
@EntityListeners(AuditEntityListener.class)
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Dossier extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numeroDossier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "personne_id", nullable = false)
    private Personne client;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DossierStatut statut = DossierStatut.NOUVEAU;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "segment_id")
    private Segment segment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinTable(
            name = "portfolio",
            schema = "ops_mgmt",
            joinColumns = @JoinColumn(name = "dossier_id"),
            inverseJoinColumns = @JoinColumn(name = "agent_id")
    )
    @org.hibernate.annotations.SQLJoinTableRestriction("statut_affectation = 'ACTIF'")
    private Agent agent;

    @Column(name = "date_entree", nullable = false)
    private LocalDate dateEntree = LocalDate.now();

    @Column(name = "date_cloture")
    private LocalDate dateCloture;

    @Column(name = "solde", nullable = false, precision = 15, scale = 2)
    private BigDecimal solde = BigDecimal.ZERO;

    @Column(name = "montant_provision", precision = 15, scale = 2)
    private BigDecimal montantProvision = BigDecimal.ZERO;

    @Column(name = "montant_initial", precision = 15, scale = 2)
    private BigDecimal montantTotalDossier;

    @Column(name = "categorie", length = 50)
    private String categorie;

    @Column(name = "score", precision = 5, scale = 2)
    private BigDecimal scoreActuel;

    @Column(name = "classe_risque", length = 20)
    private String riskClass = "FAIBLE";

    @Column(name = "recommandation", length = 50)
    private String recommandation;

    @Column(name = "score_modele_version", length = 20)
    private String scoreModeleVersion;

    @Column(name = "workflow_process_id", length = 100)
    private String workflowProcessId;

    @Column(name = "workflow_etape", length = 50)
    private String workflowEtape;

    @Column(name = "workflow_sla_deadline")
    private LocalDateTime workflowSlaDeadline;

    @Column(name = "workflow_sla_breach")
    private Boolean workflowSlaBreach = false;

    @Transient
    public BigDecimal getMontantRecouvre() {
        if (montantTotalDossier == null) return BigDecimal.ZERO;
        if (solde == null) return BigDecimal.ZERO;
        return montantTotalDossier.subtract(solde).max(BigDecimal.ZERO);
    }

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Credit> credits = new ArrayList<>();

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Garantie> garanties = new ArrayList<>();

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PieceJointe> piecesJointes = new ArrayList<>();
}
