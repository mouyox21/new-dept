package com.debtcollector.bff.module.dossier.repository;

import com.debtcollector.bff.module.dossier.entity.Credit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreditRepository extends JpaRepository<Credit, Long> {
    List<Credit> findByDossierId(Long dossierId);
}
