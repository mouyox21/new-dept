package com.debtcollector.bff.module.reclamation.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification", schema = "reclamation_mgmt")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String message;

    @Builder.Default
    private Boolean lu = false;

    @Column(name = "envoye_le")
    @Builder.Default
    private LocalDateTime envoyeLe = LocalDateTime.now();
}
