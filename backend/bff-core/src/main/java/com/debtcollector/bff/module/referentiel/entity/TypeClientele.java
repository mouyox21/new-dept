package com.debtcollector.bff.module.referentiel.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "type_clientele", schema = "referentiel_mgmt")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TypeClientele {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @Column(nullable = false, length = 50)
    private String libelle;
}
