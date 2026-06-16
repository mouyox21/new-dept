package com.debtcollector.bff.module.referentiel.repository;

import com.debtcollector.bff.module.referentiel.entity.Entite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EntiteRepository extends JpaRepository<Entite, Long> {
    Optional<Entite> findByCode(String code);
}
