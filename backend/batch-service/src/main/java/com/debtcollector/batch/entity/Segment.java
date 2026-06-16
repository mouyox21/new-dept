package com.debtcollector.batch.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "segment", schema = "dossier_mgmt")
@Data
public class Segment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;
}
