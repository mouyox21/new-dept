package com.debtcollector.bff.module.reclamation.repository;

import com.debtcollector.bff.module.reclamation.entity.HistoriqueReclamation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistoriqueReclamationRepository extends JpaRepository<HistoriqueReclamation, Long> {
    List<HistoriqueReclamation> findByReclamationIdOrderByModifieLeDesc(Long reclamationId);
}
