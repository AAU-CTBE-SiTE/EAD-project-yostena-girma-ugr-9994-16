package com.mindcare.clinic.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilityRequest(
        Long psychiatristId,
        @NotNull @FutureOrPresent LocalDate availableDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime
) {
}
