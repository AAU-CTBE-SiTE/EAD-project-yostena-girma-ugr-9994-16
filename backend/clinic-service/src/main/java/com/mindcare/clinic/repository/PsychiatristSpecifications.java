package com.mindcare.clinic.repository;

import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.domain.Specialization;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class PsychiatristSpecifications {

    private PsychiatristSpecifications() {
    }

    public static Specification<Psychiatrist> withFilters(String name, Long specializationId, Boolean active) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (name != null && !name.isBlank()) {
                String pattern = "%" + name.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("lastName")), pattern)
                ));
            }
            if (active != null) {
                predicates.add(criteriaBuilder.equal(root.get("active"), active));
            }
            if (specializationId != null) {
                Join<Psychiatrist, Specialization> specializations = root.join("specializations");
                predicates.add(criteriaBuilder.equal(specializations.get("id"), specializationId));
                query.distinct(true);
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
