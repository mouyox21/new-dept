package com.debtcollector.bff.shared.audit;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log", schema = "audit_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entite", nullable = false, length = 100)
    private String entityName;

    @Column(name = "entite_id")
    private Long entityId;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(name = "ancien_etat", columnDefinition = "jsonb")
    private String oldValue;

    @Column(name = "nouvel_etat", columnDefinition = "jsonb")
    private String newValue;

    @Column(name = "effectue_par", nullable = false, length = 100)
    private String performedBy;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime performedAt = LocalDateTime.now();

    @Column(name = "ip_address", length = 50)
    private String ipAddress;
}
