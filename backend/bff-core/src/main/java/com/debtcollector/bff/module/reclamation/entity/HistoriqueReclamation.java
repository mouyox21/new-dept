package com.debtcollector.bff.module.reclamation.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "historique_reclamation", schema = "reclamation_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoriqueReclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reclamation_id", nullable = false)
    private Reclamation reclamation;

    @Column(name = "statut_precedent", length = 20)
    private String statutPrecedent;

    @Column(name = "statut_nouveau", nullable = false, length = 20)
    private String statutNouveau;

    @Column(name = "modifie_par", nullable = false, length = 50)
    private String modifiePar;

    @Column(name = "modifie_le")
    @Builder.Default
    private LocalDateTime modifieLe = LocalDateTime.now();

    @Column(name = "commentaire_action", length = 255)
    private String commentaireAction;
}
