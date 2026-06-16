package com.debtcollector.bff.module.client.repository;

import com.debtcollector.bff.module.client.entity.Personne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonneRepository extends JpaRepository<Personne, Long> {
    Optional<Personne> findByReference(String reference);
}
