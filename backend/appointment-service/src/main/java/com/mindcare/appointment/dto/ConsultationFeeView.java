package com.mindcare.appointment.dto;

import java.math.BigDecimal;

public record ConsultationFeeView(
        Long id,
        Long psychiatristId,
        BigDecimal amount,
        String currency,
        int durationMinutes,
        boolean active
) {
}
