package com.debtcollector.bff.module.scoring.service;

import com.debtcollector.bff.module.client.entity.PersonnePhysique;
import com.debtcollector.bff.module.dossier.entity.Credit;
import com.debtcollector.bff.module.dossier.entity.Dossier;
import com.debtcollector.bff.module.dossier.entity.Garantie;
import com.debtcollector.bff.module.dossier.repository.DossierRepository;
import com.debtcollector.bff.module.portfolio.entity.Evenement;
import com.debtcollector.bff.module.portfolio.entity.EvenementType;
import com.debtcollector.bff.module.portfolio.repository.EvenementRepository;
import com.debtcollector.bff.module.scoring.client.ScoringServiceClient;
import com.debtcollector.bff.module.scoring.dto.ScoringRequestDto;
import com.debtcollector.bff.module.scoring.dto.ScoringResponseDto;
import com.debtcollector.bff.module.scoring.entity.HistoriqueScore;
import com.debtcollector.bff.module.scoring.repository.HistoriqueScoreRepository;
import com.debtcollector.bff.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ScoringServiceImpl implements IScoringService {

    private final DossierRepository dossierRepository;
    private final EvenementRepository evenementRepository;
    private final HistoriqueScoreRepository historiqueScoreRepository;
    private final ScoringServiceClient scoringServiceClient;

    @Override
    public ScoringResponseDto computeAndSaveScore(Long dossierId) {
        log.info("Calcul dynamique et enregistrement du score pour le dossier ID {}", dossierId);
        
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable avec l'ID: " + dossierId));

        double solde = dossier.getCredits().stream()
                .mapToDouble(c -> c.getSoldeDebiteur().doubleValue())
                .sum();

        double montantInitial = dossier.getCredits().stream()
                .mapToDouble(c -> c.getMontantInitial().doubleValue())
                .sum();

        int echeancesImpayees = dossier.getCredits().stream()
                .mapToInt(Credit::getEcheanceImpayee)
                .sum();

        int delaiJours = dossier.getCredits().stream()
                .mapToInt(Credit::getNombreJoursRetard)
                .max()
                .orElse(0);

        List<Evenement> events = evenementRepository.findByDossierIdOrderByDateEvenementDesc(dossierId);
        int nbContacts = (int) events.stream()
                .filter(e -> e.getTypeEvenement() == EvenementType.APPEL || e.getTypeEvenement() == EvenementType.VISITE)
                .count();

        int nbPromessesNonTenues = (int) events.stream()
                .filter(e -> "ECHOUE".equals(e.getStatutAction().name()) && e.getDescription() != null && e.getDescription().toLowerCase().contains("promesse"))
                .count();

        double valeurGaranties = dossier.getGaranties().stream()
                .mapToDouble(g -> g.getValeurEstimee().doubleValue())
                .sum();

        String typeGarantie = dossier.getGaranties().stream()
                .map(Garantie::getTypeGarantie)
                .findFirst()
                .orElse("AUCUNE");

        String typePersonne = (dossier.getClient() instanceof PersonnePhysique) ? "PHYSIQUE" : "MORALE";

        int ancienneteJours = 0;
        if (dossier.getClient().getCreatedAt() != null) {
            ancienneteJours = (int) ChronoUnit.DAYS.between(dossier.getClient().getCreatedAt(), LocalDateTime.now());
        }

        String segmentCode = dossier.getSegment() != null ? dossier.getSegment().getCode() : "STANDARD";

        ScoringRequestDto request = ScoringRequestDto.builder()
                .dossier_id(dossierId)
                .solde(solde)
                .montant_provision(0.0)
                .montant_initial(montantInitial)
                .taux_interet(5.0)
                .nombre_echeances(12)
                .echeances_impayees(echeancesImpayees)
                .delai_premier_impaye_jours(delaiJours)
                .nombre_contacts_precedents(nbContacts)
                .nombre_promesses_non_tenues(nbPromessesNonTenues)
                .valeur_garanties(valeurGaranties)
                .type_garantie_principale(typeGarantie)
                .type_personne(typePersonne)
                .anciennete_client_jours(ancienneteJours)
                .nombre_reclamations(0)
                .segment_code(segmentCode)
                .build();

        ScoringResponseDto response = scoringServiceClient.evaluateScore(request);

        Map<String, Object> shapFactors = new HashMap<>();
        if (response.getFacteurs_principaux() != null) {
            for (var f : response.getFacteurs_principaux()) {
                shapFactors.put(f.getFeature(), f.getImpact());
            }
        }

        HistoriqueScore history = HistoriqueScore.builder()
                .dossier(dossier)
                .score(java.math.BigDecimal.valueOf(response.getScore()))
                .riskClass(response.getClasse_risque())
                .facteursExplicatifs(shapFactors)
                .build();
        
        historiqueScoreRepository.save(history);

        dossier.setScoreActuel(java.math.BigDecimal.valueOf(response.getScore()));
        dossier.setRiskClass(response.getClasse_risque());
        dossierRepository.save(dossier);

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistoriqueScore> getScoreHistory(Long dossierId) {
        return historiqueScoreRepository.findByDossierIdOrderByCalculeLeDesc(dossierId);
    }
}
