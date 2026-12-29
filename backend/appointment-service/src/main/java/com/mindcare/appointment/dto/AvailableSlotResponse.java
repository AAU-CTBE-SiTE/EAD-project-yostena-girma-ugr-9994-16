package com.mindcare.appointment.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailableSlotResponse(
        Long psychiatristId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int durationMinutes
) {
}
