package com.debtcollector.bff.module.dossier.service;

import com.debtcollector.bff.module.dossier.dto.DossierCreateDto;
import com.debtcollector.bff.module.dossier.dto.DossierDto;
import com.debtcollector.bff.module.dossier.dto.PieceJointeDto;
import com.debtcollector.bff.shared.audit.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

public interface IDossierService {
    Page<DossierDto> getDossiers(
            String segment,
            String statut,
            Integer minScore,
            Integer maxScore,
            Long agentId,
            String search,
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            Pageable pageable);

    DossierDto getDossierById(Long id);
    DossierDto createDossier(DossierCreateDto dto);
    DossierDto updateDossier(Long id, DossierDto dto);
    DossierDto changeStatut(Long id, String statut);
    void deleteDossier(Long id);
    List<AuditLog> getDossierAuditHistory(Long id);

    PieceJointeDto uploadPieceJointe(Long dossierId, MultipartFile file);
    InputStream downloadPieceJointe(Long pieceId);
    void deletePieceJointe(Long pieceId);
}
