package com.debtcollector.bff.module.reclamation.entity;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reclamation", schema = "reclamation_mgmt")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Reclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @Column(name = "numero_reclamation", nullable = false, unique = true, length = 50)
    private String numeroReclamation;

    @Column(nullable = false, length = 150)
    private String objet;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 20)
    private String statut = "OUVERT"; // 'OUVERT', 'EN_COURS', 'RESOLU', 'REJETE'

    @Column(nullable = false, length = 15)
    private String priorite = "MOYENNE"; // 'BASSE', 'MOYENNE', 'HAUTE', 'CRITIQUE'

    @Column(name = "date_creation")
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column(name = "date_resolution")
    private LocalDateTime dateResolution;

    @Column(name = "cloture_par", length = 50)
    private String cloturePar;

    @OneToMany(mappedBy = "reclamation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CommentaireReclamation> commentaires = new ArrayList<>();

    @OneToMany(mappedBy = "reclamation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HistoriqueReclamation> historiques = new ArrayList<>();
}
