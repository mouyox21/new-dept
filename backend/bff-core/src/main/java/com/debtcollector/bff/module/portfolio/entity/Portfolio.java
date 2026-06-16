package com.debtcollector.bff.module.portfolio.entity;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "portfolio", schema = "ops_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(name = "statut_affectation", length = 30)
    @Builder.Default
    private String statutAffectation = "ACTIF";

    @Column(name = "date_affectation")
    @Builder.Default
    private LocalDateTime dateAffectation = LocalDateTime.now();

    @Column(name = "date_fin")
    private LocalDateTime dateFin;

    @Column(name = "notes", length = 255)
    private String notes;
}
