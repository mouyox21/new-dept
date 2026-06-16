package com.debtcollector.bff.module.portfolio.service;

import com.debtcollector.bff.module.portfolio.dto.AgentDto;
import com.debtcollector.bff.module.portfolio.dto.EvenementDto;
import com.debtcollector.bff.module.portfolio.dto.PortfolioDto;

import java.util.List;

public interface IPortfolioService {
    PortfolioDto getPortfolioByAgent(Long agentId);
    PortfolioDto assignDossiersToAgent(Long agentId, List<Long> dossierIds);
    EvenementDto createEvenement(EvenementDto dto);
    List<EvenementDto> getEvenementsByDossier(Long dossierId);
    List<AgentDto> getAllAgents();
    AgentDto getAgentById(Long id);
    AgentDto createAgent(AgentDto dto);
}
