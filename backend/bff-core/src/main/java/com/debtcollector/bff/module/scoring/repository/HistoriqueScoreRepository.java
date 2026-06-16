package com.debtcollector.bff.module.scoring.repository;

import com.debtcollector.bff.module.scoring.entity.HistoriqueScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistoriqueScoreRepository extends JpaRepository<HistoriqueScore, Long> {
    List<HistoriqueScore> findByDossierIdOrderByCalculeLeDesc(Long dossierId);
}
