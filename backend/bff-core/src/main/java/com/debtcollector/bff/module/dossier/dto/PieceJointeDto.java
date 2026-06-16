package com.debtcollector.bff.module.dossier.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PieceJointeDto {
    private Long id;
    private String nomFichier;
    private String minioBucket;
    private String minioKey;
    private String contentType;
    private Long tailleOctets;
    private String uploadedBy;
    private LocalDateTime createdAt;
}
