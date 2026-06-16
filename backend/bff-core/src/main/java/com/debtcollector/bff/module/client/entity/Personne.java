package com.debtcollector.bff.module.client.entity;

import com.debtcollector.bff.module.referentiel.entity.TypeClientele;
import com.debtcollector.bff.shared.audit.AuditEntityListener;
import com.debtcollector.bff.shared.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "personne", schema = "client_mgmt")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "type_personne", discriminatorType = DiscriminatorType.STRING)
@EntityListeners(AuditEntityListener.class)
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public abstract class Personne extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String reference;

    @Column(length = 100)
    private String email;

    @Column(length = 20)
    private String telephone;

    @Column(columnDefinition = "text")
    private String adresse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_clientele_id")
    private TypeClientele typeClientele;

    @Column(name = "type_personne", insertable = false, updatable = false)
    private String typePersonne;
}
