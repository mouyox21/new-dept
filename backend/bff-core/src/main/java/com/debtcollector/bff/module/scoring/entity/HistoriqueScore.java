package com.debtcollector.bff.module.scoring.entity;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "historique_scores", schema = "scoring_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoriqueScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dossier_id", nullable = false)
    private Dossier dossier;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "classe_risque", nullable = false, length = 20)
    private String riskClass;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "facteurs_principaux", columnDefinition = "jsonb")
    private Map<String, Object> facteursExplicatifs;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime calculeLe = LocalDateTime.now();
}
