package com.debtcollector.bff.module.reclamation.repository;

import com.debtcollector.bff.module.reclamation.entity.CommentaireReclamation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentaireReclamationRepository extends JpaRepository<CommentaireReclamation, Long> {
    List<CommentaireReclamation> findByReclamationIdOrderByCreeLeAsc(Long reclamationId);
}
