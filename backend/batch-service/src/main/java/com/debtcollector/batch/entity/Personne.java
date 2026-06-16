package com.debtcollector.batch.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "personne", schema = "client_mgmt")
@Data
public class Personne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "type_personne", nullable = false)
    private String typePersonne; // PHYSIQUE, MORALE

    private String telephone;
    private String email;
}
