package com.mindcare.appointment.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record WalkInAppointmentRequest(
        @NotNull Long patientId,
        @NotNull Long psychiatristId,
        @NotNull @FutureOrPresent LocalDate appointmentDate,
        @NotNull LocalTime startTime,
        @Size(max = 500) String reason
) {
}
