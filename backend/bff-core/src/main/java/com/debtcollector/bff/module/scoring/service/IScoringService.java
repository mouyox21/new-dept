package com.debtcollector.bff.module.scoring.service;

import com.debtcollector.bff.module.scoring.dto.ScoringResponseDto;
import com.debtcollector.bff.module.scoring.entity.HistoriqueScore;

import java.util.List;

public interface IScoringService {
    ScoringResponseDto computeAndSaveScore(Long dossierId);
    List<HistoriqueScore> getScoreHistory(Long dossierId);
}
