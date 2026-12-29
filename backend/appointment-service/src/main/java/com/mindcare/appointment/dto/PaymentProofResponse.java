package com.mindcare.appointment.dto;

import com.mindcare.appointment.domain.PaymentProofStatus;

import java.time.Instant;

public record PaymentProofResponse(
        Long id,
        Long appointmentId,
        Long uploadedByUserId,
        String originalFilename,
        String contentType,
        long fileSize,
        PaymentProofStatus status,
        String reviewNote,
        Long reviewedByUserId,
        Instant uploadedAt,
        Instant reviewedAt
) {
}
