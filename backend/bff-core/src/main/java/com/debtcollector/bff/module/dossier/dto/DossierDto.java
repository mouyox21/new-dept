package com.debtcollector.bff.module.dossier.dto;

import com.debtcollector.bff.module.client.dto.PersonneDto;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class DossierDto {
    private Long id;
    private String numeroDossier;
    private PersonneDto client;
    private String statut;
    private Long segmentId;
    private String segmentCode;
    private String segmentLibelle;
    private Long agentId;
    private String agentUsername;
    private String agentNom;
    private String agentPrenom;
    private LocalDateTime dateEntree;
    private LocalDateTime dateCloture;
    private BigDecimal montantTotalDossier;
    private BigDecimal montantRecouvre;
    private Integer scoreActuel;
    private String riskClass;
    private List<CreditDto> credits;
    private List<GarantieDto> garanties;
    private List<PieceJointeDto> piecesJointes;
    private Integer version;
}
