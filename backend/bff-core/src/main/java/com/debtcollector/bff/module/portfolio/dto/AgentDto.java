package com.debtcollector.bff.module.portfolio.dto;

import lombok.Data;

@Data
public class AgentDto {
    private Long id;
    private String username;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String role;
    private String statut;
    private Integer chargeTravail;
}
