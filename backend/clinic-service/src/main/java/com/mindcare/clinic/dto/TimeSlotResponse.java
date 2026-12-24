package com.mindcare.clinic.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record TimeSlotResponse(
        Long psychiatristId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        int durationMinutes
) {
}
