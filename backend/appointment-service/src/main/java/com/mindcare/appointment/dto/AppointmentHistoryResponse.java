package com.mindcare.appointment.dto;

import com.mindcare.appointment.domain.AppointmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentHistoryResponse(
        Long id,
        Long appointmentId,
        AppointmentStatus fromStatus,
        AppointmentStatus toStatus,
        String action,
        String note,
        Long changedByUserId,
        LocalDate previousDate,
        LocalTime previousStartTime,
        LocalDate newDate,
        LocalTime newStartTime,
        Instant changedAt
) {
}
