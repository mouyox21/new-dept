package com.debtcollector.bff.module.portfolio.dto;

import com.debtcollector.bff.module.dossier.dto.DossierDto;
import lombok.Data;

import java.util.List;

@Data
public class PortfolioDto {
    private Long id;
    private AgentDto agent;
    private String description;
    private List<DossierDto> dossiers;
}
