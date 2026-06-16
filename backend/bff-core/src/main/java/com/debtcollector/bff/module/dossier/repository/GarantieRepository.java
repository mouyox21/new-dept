package com.debtcollector.bff.module.dossier.repository;

import com.debtcollector.bff.module.dossier.entity.Garantie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GarantieRepository extends JpaRepository<Garantie, Long> {
    List<Garantie> findByDossierId(Long dossierId);
}
