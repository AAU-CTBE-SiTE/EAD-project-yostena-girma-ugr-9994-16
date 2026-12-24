package com.mindcare.clinic.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ConsultationFeeResponse(
        Long id,
        Long psychiatristId,
        BigDecimal amount,
        String currency,
        int durationMinutes,
        boolean active,
        LocalDate effectiveFrom
) {
}
