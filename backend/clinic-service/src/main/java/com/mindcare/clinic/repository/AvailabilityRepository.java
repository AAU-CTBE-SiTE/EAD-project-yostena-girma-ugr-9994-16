package com.mindcare.clinic.repository;

import com.mindcare.clinic.domain.Availability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    List<Availability> findByPsychiatristIdAndAvailableDateBetweenOrderByAvailableDateAscStartTimeAsc(
            Long psychiatristId,
            LocalDate from,
            LocalDate to
    );

    List<Availability> findByPsychiatristIdAndAvailableDateOrderByStartTimeAsc(Long psychiatristId, LocalDate availableDate);
}
