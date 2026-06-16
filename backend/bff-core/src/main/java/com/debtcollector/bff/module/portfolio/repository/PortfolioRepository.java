package com.debtcollector.bff.module.portfolio.repository;

import com.debtcollector.bff.module.portfolio.entity.Portfolio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {
    List<Portfolio> findByAgentIdAndStatutAffectation(Long agentId, String statutAffectation);
    List<Portfolio> findByAgentUsernameAndStatutAffectation(String username, String statutAffectation);
    Optional<Portfolio> findByDossierIdAndStatutAffectation(Long dossierId, String statutAffectation);
}
