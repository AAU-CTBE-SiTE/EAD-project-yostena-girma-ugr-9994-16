package com.mindcare.appointment.dto;

import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.BookingType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentResponse(
        Long id,
        Long patientId,
        Long psychiatristId,
        Long psychiatristUserId,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        int durationMinutes,
        BigDecimal feeAmount,
        String currency,
        AppointmentStatus status,
        BookingType bookingType,
        String reason,
        Instant createdAt,
        Instant updatedAt
) {
}
