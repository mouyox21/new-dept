package com.debtcollector.bff.module.referentiel.repository;

import com.debtcollector.bff.module.referentiel.entity.TypeClientele;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TypeClienteleRepository extends JpaRepository<TypeClientele, Long> {
    Optional<TypeClientele> findByCode(String code);
}
