package com.debtcollector.batch.repository;

import com.debtcollector.batch.entity.Dossier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DossierRepository extends JpaRepository<Dossier, Long> {
    List<Dossier> findByStatut(String statut);
    List<Dossier> findByStatutIn(List<String> statuts);
}
