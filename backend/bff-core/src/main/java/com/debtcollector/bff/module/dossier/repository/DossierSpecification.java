package com.debtcollector.bff.module.dossier.repository;

import com.debtcollector.bff.module.dossier.entity.Dossier;
import com.debtcollector.bff.module.dossier.entity.DossierStatut;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DossierSpecification {

    public static Specification<Dossier> filterDossier(
            String segmentCode,
            String statut,
            Integer minScore,
            Integer maxScore,
            Long agentId,
            String search,
            LocalDateTime dateDebut,
            LocalDateTime dateFin) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (segmentCode != null && !segmentCode.isEmpty()) {
                predicates.add(cb.equal(root.join("segment").get("code"), segmentCode));
            }

            if (statut != null && !statut.isEmpty()) {
                predicates.add(cb.equal(root.get("statut"), DossierStatut.valueOf(statut)));
            }

            if (minScore != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("scoreActuel"), minScore));
            }

            if (maxScore != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("scoreActuel"), maxScore));
            }

            if (agentId != null) {
                predicates.add(cb.equal(root.join("agent").get("id"), agentId));
            }

            if (dateDebut != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dateEntree"), dateDebut));
            }

            if (dateFin != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dateEntree"), dateFin));
            }

            if (search != null && !search.isEmpty()) {
                String searchPattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("numeroDossier")), searchPattern),
                        cb.like(cb.lower(root.join("client").get("reference")), searchPattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
