package com.debtcollector.bff.module.workflow.rules;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SegmentationFact {
    private String typePersonne; // PHYSIQUE, MORALE
    private BigDecimal solde;
    private int echeancesImpayees;
    private int delaiJours;
    private String riskClass;

    // Outputs computed by the rules engine
    private String segmentCode;
    private String priorite;
    private boolean critique;
    private String decisionLog = "";

    public void appendLog(String log) {
        if (this.decisionLog == null || this.decisionLog.isEmpty()) {
            this.decisionLog = log;
        } else {
            this.decisionLog += " | " + log;
        }
    }
}
