package com.mindcare.clinic.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ConsultationFeeRequest(
        Long psychiatristId,
        @NotNull @DecimalMin("0.00") BigDecimal amount,
        @Size(max = 8) String currency,
        LocalDate effectiveFrom
) {
}
