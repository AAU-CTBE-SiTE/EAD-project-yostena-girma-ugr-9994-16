package com.mindcare.clinic.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilityResponse(
        Long id,
        Long psychiatristId,
        LocalDate availableDate,
        LocalTime startTime,
        LocalTime endTime
) {
}
