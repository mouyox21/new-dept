package com.debtcollector.bff.module.reclamation.repository;

import com.debtcollector.bff.module.reclamation.entity.Reclamation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {
    Optional<Reclamation> findByNumeroReclamation(String numeroReclamation);
    List<Reclamation> findByDossierId(Long dossierId);
}
