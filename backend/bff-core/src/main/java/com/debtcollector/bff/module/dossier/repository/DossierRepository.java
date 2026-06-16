package com.debtcollector.bff.module.dossier.repository;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DossierRepository extends JpaRepository<Dossier, Long>, JpaSpecificationExecutor<Dossier> {
    Optional<Dossier> findByNumeroDossier(String numeroDossier);
}
