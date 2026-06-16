package com.debtcollector.bff.module.dossier.service;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.S3Object;
import com.debtcollector.bff.module.client.entity.Personne;
import com.debtcollector.bff.module.client.entity.PersonneMorale;
import com.debtcollector.bff.module.client.entity.PersonnePhysique;
import com.debtcollector.bff.module.client.repository.PersonneRepository;
import com.debtcollector.bff.module.referentiel.entity.Devise;
import com.debtcollector.bff.module.referentiel.entity.Segment;
import com.debtcollector.bff.module.referentiel.entity.TypeClientele;
import com.debtcollector.bff.module.referentiel.repository.DeviseRepository;
import com.debtcollector.bff.module.referentiel.repository.SegmentRepository;
import com.debtcollector.bff.module.referentiel.repository.TypeClienteleRepository;
import com.debtcollector.bff.module.dossier.dto.*;
import com.debtcollector.bff.module.dossier.entity.*;
import com.debtcollector.bff.module.dossier.repository.*;
import com.debtcollector.bff.shared.audit.AuditLog;
import com.debtcollector.bff.shared.audit.AuditLogRepository;
import com.debtcollector.bff.shared.exception.BusinessException;
import com.debtcollector.bff.shared.exception.ResourceNotFoundException;
import com.debtcollector.bff.shared.security.SecurityUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DossierServiceImpl implements IDossierService {

    private final DossierRepository dossierRepository;
    private final CreditRepository creditRepository;
    private final GarantieRepository garantieRepository;
    private final PieceJointeRepository pieceJointeRepository;
    private final PersonneRepository personneRepository;
    private final TypeClienteleRepository typeClienteleRepository;
    private final SegmentRepository segmentRepository;
    private final DeviseRepository deviseRepository;
    private final AuditLogRepository auditLogRepository;
    private final ModelMapper modelMapper;
    private final AmazonS3 amazonS3;

    @Value("${minio.bucket}")
    private String bucketName;

    @PostConstruct
    public void init() {
        try {
            if (!amazonS3.doesBucketExistV2(bucketName)) {
                log.info("Création du bucket MinIO dans le service: {}", bucketName);
                amazonS3.createBucket(bucketName);
            }
        } catch (Exception e) {
            log.warn("MinIO bucket initialisation ignorée (sera gérée au premier appel): {}", e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DossierDto> getDossiers(
            String segment,
            String statut,
            Integer minScore,
            Integer maxScore,
            Long agentId,
            String search,
            LocalDateTime dateDebut,
            LocalDateTime dateFin,
            Pageable pageable) {
        
        Specification<Dossier> spec = DossierSpecification.filterDossier(
                segment, statut, minScore, maxScore, agentId, search, dateDebut, dateFin
        );
        
        Page<Dossier> dossiers = dossierRepository.findAll(spec, pageable);
        return dossiers.map(d -> modelMapper.map(d, DossierDto.class));
    }

    @Override
    @Transactional(readOnly = true)
    public DossierDto getDossierById(Long id) {
        Dossier dossier = dossierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable avec l'ID: " + id));
        return modelMapper.map(dossier, DossierDto.class);
    }

    @Override
    public DossierDto createDossier(DossierCreateDto dto) {
        log.info("Création du dossier numéro {}", dto.getNumeroDossier());
        
        Personne client = personneRepository.findByReference(dto.getClientReference()).orElse(null);
        if (client == null) {
            TypeClientele tc = typeClienteleRepository.findByCode(dto.getTypeClienteleCode())
                    .orElseThrow(() -> new ResourceNotFoundException("Type clientèle introuvable pour le code: " + dto.getTypeClienteleCode()));
            
            if ("PHYSIQUE".equalsIgnoreCase(dto.getClientTypePersonne())) {
                PersonnePhysique pp = new PersonnePhysique();
                pp.setReference(dto.getClientReference());
                pp.setEmail(dto.getClientEmail());
                pp.setTelephone(dto.getClientTelephone());
                pp.setAdresse(dto.getClientAdresse());
                pp.setTypeClientele(tc);
                pp.setNom(dto.getClientNom());
                pp.setPrenom(dto.getClientPrenom());
                pp.setCin(dto.getClientCin());
                client = personneRepository.save(pp);
            } else {
                PersonneMorale pm = new PersonneMorale();
                pm.setReference(dto.getClientReference());
                pm.setEmail(dto.getClientEmail());
                pm.setTelephone(dto.getClientTelephone());
                pm.setAdresse(dto.getClientAdresse());
                pm.setTypeClientele(tc);
                pm.setRaisonSociale(dto.getClientRaisonSociale());
                pm.setRc(dto.getClientRc());
                client = personneRepository.save(pm);
            }
        }

        Dossier dossier = new Dossier();
        dossier.setNumeroDossier(dto.getNumeroDossier());
        dossier.setClient(client);
        dossier.setStatut(DossierStatut.NOUVEAU);
        dossier.setRiskClass("FAIBLE");
        dossier.setScoreActuel(BigDecimal.valueOf(50));

        BigDecimal montantTotal = BigDecimal.ZERO;
        List<Credit> credits = new ArrayList<>();
        if (dto.getCredits() != null) {
            for (CreditDto cDto : dto.getCredits()) {
                Credit credit = modelMapper.map(cDto, Credit.class);
                credit.setDossier(dossier);
                
                if (cDto.getDeviseCode() != null) {
                    Devise devise = deviseRepository.findByCode(cDto.getDeviseCode()).orElse(null);
                    credit.setDevise(devise);
                }
                
                credits.add(credit);
                montantTotal = montantTotal.add(credit.getSoldeDebiteur());
            }
        }
        dossier.setCredits(credits);
        dossier.setMontantTotalDossier(montantTotal);

        List<Garantie> garanties = new ArrayList<>();
        if (dto.getGaranties() != null) {
            for (GarantieDto gDto : dto.getGaranties()) {
                Garantie garantie = modelMapper.map(gDto, Garantie.class);
                garantie.setDossier(dossier);
                garanties.add(garantie);
            }
        }
        dossier.setGaranties(garanties);

        Dossier saved = dossierRepository.save(dossier);
        return modelMapper.map(saved, DossierDto.class);
    }

    @Override
    public DossierDto updateDossier(Long id, DossierDto dto) {
        Dossier dossier = dossierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable"));
        
        dossier.setScoreActuel(dto.getScoreActuel() != null ? BigDecimal.valueOf(dto.getScoreActuel()) : null);
        dossier.setRiskClass(dto.getRiskClass());
        if (dto.getMontantRecouvre() != null && dossier.getMontantTotalDossier() != null) {
            dossier.setSolde(dossier.getMontantTotalDossier().subtract(dto.getMontantRecouvre()).max(BigDecimal.ZERO));
        }
        
        Dossier saved = dossierRepository.save(dossier);
        return modelMapper.map(saved, DossierDto.class);
    }

    @Override
    public DossierDto changeStatut(Long id, String statut) {
        Dossier dossier = dossierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable"));
        
        DossierStatut newStatut = DossierStatut.valueOf(statut);
        dossier.setStatut(newStatut);
        if (newStatut == DossierStatut.CLOTURE) {
            dossier.setDateCloture(java.time.LocalDate.now());
        }
        
        Dossier saved = dossierRepository.save(dossier);
        return modelMapper.map(saved, DossierDto.class);
    }

    @Override
    public void deleteDossier(Long id) {
        Dossier dossier = dossierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable"));
        dossierRepository.delete(dossier);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> getDossierAuditHistory(Long id) {
        return auditLogRepository.findByEntityNameAndEntityIdOrderByPerformedAtDesc("Dossier", id);
    }

    @Override
    public PieceJointeDto uploadPieceJointe(Long dossierId, MultipartFile file) {
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable"));

        String originalFilename = file.getOriginalFilename();
        String minioPath = "dossier-" + dossierId + "/" + UUID.randomUUID() + "_" + originalFilename;

        try {
            // Assure bucket exists
            if (!amazonS3.doesBucketExistV2(bucketName)) {
                amazonS3.createBucket(bucketName);
            }

            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(file.getContentType());
            metadata.setContentLength(file.getSize());

            amazonS3.putObject(bucketName, minioPath, file.getInputStream(), metadata);

            PieceJointe pj = PieceJointe.builder()
                    .dossier(dossier)
                    .nomFichier(originalFilename)
                    .minioPath(minioPath)
                    .contentType(file.getContentType())
                    .tailleOctets(file.getSize())
                    .uploadedBy(SecurityUtils.getCurrentUserUsername())
                    .build();

            PieceJointe saved = pieceJointeRepository.save(pj);
            return modelMapper.map(saved, PieceJointeDto.class);
        } catch (Exception e) {
            log.error("Échec de l'upload vers MinIO pour le dossier {}", dossierId, e);
            throw new BusinessException("Impossible d'uploader la pièce jointe: " + e.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public InputStream downloadPieceJointe(Long pieceId) {
        PieceJointe pj = pieceJointeRepository.findById(pieceId)
                .orElseThrow(() -> new ResourceNotFoundException("Pièce jointe introuvable"));
        try {
            S3Object s3Object = amazonS3.getObject(bucketName, pj.getMinioPath());
            return s3Object.getObjectContent();
        } catch (Exception e) {
            log.error("Échec du téléchargement MinIO pour le fichier {}", pj.getMinioPath(), e);
            throw new BusinessException("Impossible de lire le fichier de pièce jointe.");
        }
    }

    @Override
    public void deletePieceJointe(Long pieceId) {
        PieceJointe pj = pieceJointeRepository.findById(pieceId)
                .orElseThrow(() -> new ResourceNotFoundException("Pièce jointe introuvable"));
        try {
            amazonS3.deleteObject(bucketName, pj.getMinioPath());
            pieceJointeRepository.delete(pj);
        } catch (Exception e) {
            log.error("Échec de la suppression MinIO pour le fichier {}", pj.getMinioPath(), e);
            throw new BusinessException("Impossible de supprimer la pièce jointe.");
        }
    }
}
