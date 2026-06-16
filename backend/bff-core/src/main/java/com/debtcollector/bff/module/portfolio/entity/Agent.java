package com.debtcollector.bff.module.portfolio.entity;

import com.debtcollector.bff.shared.audit.AuditEntityListener;
import com.debtcollector.bff.shared.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "agent", schema = "ops_mgmt")
@EntityListeners(AuditEntityListener.class)
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Agent extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "keycloak_id", nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String telephone;

    @Column(nullable = false, length = 20)
    private String role; // 'AGENT', 'SUPERVISEUR', 'ADMIN'

    @Column(name = "actif", nullable = false)
    private Boolean actif = true;

    @Transient
    private Integer chargeTravail = 0;

    public String getStatut() {
        return Boolean.TRUE.equals(actif) ? "ACTIF" : "INACTIF";
    }

    public void setStatut(String statut) {
        this.actif = "ACTIF".equalsIgnoreCase(statut);
    }
}
