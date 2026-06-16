package com.debtcollector.bff.module.reclamation.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "commentaire_reclamation", schema = "reclamation_mgmt")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentaireReclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reclamation_id", nullable = false)
    private Reclamation reclamation;

    @Column(nullable = false, length = 50)
    private String auteur;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "cree_le")
    private LocalDateTime creeLe = LocalDateTime.now();
}
