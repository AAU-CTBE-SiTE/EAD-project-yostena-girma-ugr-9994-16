package com.mindcare.appointment.repository;

import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.BookingType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class AppointmentSpecifications {

    private AppointmentSpecifications() {
    }

    public static Specification<Appointment> withFilters(
            Long patientId,
            Long psychiatristId,
            Long psychiatristUserId,
            AppointmentStatus status,
            BookingType bookingType,
            LocalDate from,
            LocalDate to
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (patientId != null) {
                predicates.add(criteriaBuilder.equal(root.get("patientId"), patientId));
            }
            if (psychiatristId != null) {
                predicates.add(criteriaBuilder.equal(root.get("psychiatristId"), psychiatristId));
            }
            if (psychiatristUserId != null) {
                predicates.add(criteriaBuilder.equal(root.get("psychiatristUserId"), psychiatristUserId));
            }
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (bookingType != null) {
                predicates.add(criteriaBuilder.equal(root.get("bookingType"), bookingType));
            }
            if (from != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("appointmentDate"), from));
            }
            if (to != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("appointmentDate"), to));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
