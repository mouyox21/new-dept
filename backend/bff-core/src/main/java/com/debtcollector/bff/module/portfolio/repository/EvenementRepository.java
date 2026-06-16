package com.debtcollector.bff.module.portfolio.repository;

import com.debtcollector.bff.module.portfolio.entity.Evenement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvenementRepository extends JpaRepository<Evenement, Long> {
    List<Evenement> findByDossierIdOrderByDateEvenementDesc(Long dossierId);
}
