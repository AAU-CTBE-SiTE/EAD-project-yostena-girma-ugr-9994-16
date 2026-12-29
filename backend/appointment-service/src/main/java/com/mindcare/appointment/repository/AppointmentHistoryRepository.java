package com.mindcare.appointment.repository;

import com.mindcare.appointment.domain.AppointmentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentHistoryRepository extends JpaRepository<AppointmentHistory, Long> {

    List<AppointmentHistory> findByAppointmentIdOrderByChangedAtAsc(Long appointmentId);
}
