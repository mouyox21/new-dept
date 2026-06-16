package com.debtcollector.bff.module.portfolio.entity;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "evenement", schema = "ops_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_evenement", nullable = false, length = 30)
    private EvenementType typeEvenement;

    @Column(name = "date_evenement")
    @Builder.Default
    private LocalDateTime dateEvenement = LocalDateTime.now();

    @Column(name = "cree_par", length = 50)
    @Builder.Default
    private String creePar = "SYSTEM";

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_action", nullable = false, length = 20)
    private EvenementStatut statutAction;

    @Column(length = 255)
    private String resultat;

    @Column(name = "date_prochaine_action")
    private LocalDateTime dateProchaineAction;
}
