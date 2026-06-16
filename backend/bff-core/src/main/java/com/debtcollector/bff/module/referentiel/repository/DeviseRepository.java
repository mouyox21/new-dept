package com.debtcollector.bff.module.referentiel.repository;

import com.debtcollector.bff.module.referentiel.entity.Devise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeviseRepository extends JpaRepository<Devise, Long> {
    Optional<Devise> findByCode(String code);
}
