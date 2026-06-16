package com.debtcollector.bff.module.dossier.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "piece_jointe", schema = "dossier_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PieceJointe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @Column(name = "nom_fichier", nullable = false, length = 200)
    private String nomFichier;

    @Column(name = "minio_bucket", nullable = false, length = 100)
    @Builder.Default
    private String minioBucket = "debt-collector-docs";

    @Column(name = "minio_path", nullable = false, length = 500)
    private String minioPath;

    @Column(name = "taille_octets")
    private Long tailleOctets;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "uploaded_by", length = 100)
    @Builder.Default
    private String uploadedBy = "SYSTEM";

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getMinioKey() {
        return minioPath;
    }

    public void setMinioKey(String minioKey) {
        this.minioPath = minioKey;
    }
}
