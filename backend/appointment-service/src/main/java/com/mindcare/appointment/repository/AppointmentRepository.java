package com.mindcare.appointment.repository;

import com.mindcare.appointment.domain.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    Optional<Appointment> findBySlotLock(String slotLock);

    List<Appointment> findByPsychiatristIdAndAppointmentDateAndSlotLockIsNotNull(Long psychiatristId, LocalDate appointmentDate);

    boolean existsByPsychiatristIdAndAppointmentDateAndStartTimeAndSlotLockIsNotNull(
            Long psychiatristId,
            LocalDate appointmentDate,
            LocalTime startTime
    );
}
