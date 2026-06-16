package com.debtcollector.bff.module.portfolio.service;

import com.debtcollector.bff.module.dossier.dto.DossierDto;
import com.debtcollector.bff.module.dossier.entity.Dossier;
import com.debtcollector.bff.module.dossier.entity.DossierStatut;
import com.debtcollector.bff.module.dossier.repository.DossierRepository;
import com.debtcollector.bff.module.portfolio.dto.*;
import com.debtcollector.bff.module.portfolio.entity.*;
import com.debtcollector.bff.module.portfolio.repository.*;
import com.debtcollector.bff.shared.exception.ResourceNotFoundException;
import com.debtcollector.bff.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PortfolioServiceImpl implements IPortfolioService {

    private final AgentRepository agentRepository;
    private final PortfolioRepository portfolioRepository;
    private final EvenementRepository evenementRepository;
    private final DossierRepository dossierRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public PortfolioDto getPortfolioByAgent(Long agentId) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent introuvable"));

        List<Portfolio> activeAssignments = portfolioRepository.findByAgentIdAndStatutAffectation(agentId, "ACTIF");

        List<DossierDto> dossierDtos = activeAssignments.stream()
                .map(a -> modelMapper.map(a.getDossier(), DossierDto.class))
                .toList();

        PortfolioDto dto = new PortfolioDto();
        dto.setId(agent.getId());
        dto.setAgent(modelMapper.map(agent, AgentDto.class));
        dto.setDescription("Portfolio de " + agent.getPrenom() + " " + agent.getNom());
        dto.setDossiers(dossierDtos);

        return dto;
    }

    @Override
    public PortfolioDto assignDossiersToAgent(Long agentId, List<Long> dossierIds) {
        log.info("Assignation de {} dossiers à l'agent {}", dossierIds.size(), agentId);

        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent introuvable"));

        List<Dossier> dossiers = dossierRepository.findAllById(dossierIds);
        for (Dossier dossier : dossiers) {
            Optional<Portfolio> activeAssignment = portfolioRepository.findByDossierIdAndStatutAffectation(dossier.getId(), "ACTIF");
            if (activeAssignment.isPresent()) {
                Portfolio assignment = activeAssignment.get();
                if (assignment.getAgent().getId().equals(agentId)) {
                    continue;
                }
                assignment.setStatutAffectation("TRANSFERE");
                assignment.setDateFin(LocalDateTime.now());
                portfolioRepository.save(assignment);
            }

            Portfolio portfolio = Portfolio.builder()
                    .agent(agent)
                    .dossier(dossier)
                    .statutAffectation("ACTIF")
                    .dateAffectation(LocalDateTime.now())
                    .notes("Affecté à l'agent " + agent.getPrenom() + " " + agent.getNom())
                    .build();
            portfolioRepository.save(portfolio);

            dossier.setStatut(DossierStatut.EN_COURS);
            dossierRepository.save(dossier);
        }

        return getPortfolioByAgent(agentId);
    }

    @Override
    public EvenementDto createEvenement(EvenementDto dto) {
        log.info("Enregistrement d'un nouvel événement de type {}", dto.getTypeEvenement());

        Dossier dossier = dossierRepository.findById(dto.getDossierId())
                .orElseThrow(() -> new ResourceNotFoundException("Dossier introuvable"));

        Evenement evenement = Evenement.builder()
                .dossier(dossier)
                .typeEvenement(EvenementType.valueOf(dto.getTypeEvenement()))
                .description(dto.getDescription())
                .statutAction(EvenementStatut.valueOf(dto.getStatutAction()))
                .resultat(dto.getResultat())
                .dateProchaineAction(dto.getDateProchaineAction())
                .creePar(SecurityUtils.getCurrentUserUsername())
                .build();

        Evenement saved = evenementRepository.save(evenement);
        return modelMapper.map(saved, EvenementDto.class);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvenementDto> getEvenementsByDossier(Long dossierId) {
        return evenementRepository.findByDossierIdOrderByDateEvenementDesc(dossierId).stream()
                .map(e -> modelMapper.map(e, EvenementDto.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentDto> getAllAgents() {
        return agentRepository.findAll().stream()
                .map(a -> modelMapper.map(a, AgentDto.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AgentDto getAgentById(Long id) {
        Agent agent = agentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent introuvable"));
        return modelMapper.map(agent, AgentDto.class);
    }

    @Override
    public AgentDto createAgent(AgentDto dto) {
        Agent agent = modelMapper.map(dto, Agent.class);
        Agent saved = agentRepository.save(agent);
        return modelMapper.map(saved, AgentDto.class);
    }
}
