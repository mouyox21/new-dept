package com.debtcollector.bff.module.analytics.service;

import com.debtcollector.bff.module.analytics.dto.AgentPerformanceDto;
import com.debtcollector.bff.module.analytics.dto.DossiersByStatutDto;
import com.debtcollector.bff.module.analytics.dto.GlobalKpisDto;

import java.util.List;

public interface IAnalyticsService {
    GlobalKpisDto getGlobalKpis();
    List<DossiersByStatutDto> getDossiersDistributionByStatut();
    List<AgentPerformanceDto> getAgentsPerformance();
    void evictAnalyticsCache();
}
