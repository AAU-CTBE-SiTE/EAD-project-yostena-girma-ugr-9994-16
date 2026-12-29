package com.mindcare.appointment.mapper;

import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentHistory;
import com.mindcare.appointment.domain.PaymentProof;
import com.mindcare.appointment.dto.AppointmentHistoryResponse;
import com.mindcare.appointment.dto.AppointmentResponse;
import com.mindcare.appointment.dto.PaymentProofResponse;

public final class AppointmentMapper {

    private AppointmentMapper() {
    }

    public static AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatientId(),
                appointment.getPsychiatristId(),
                appointment.getPsychiatristUserId(),
                appointment.getAppointmentDate(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getDurationMinutes(),
                appointment.getFeeAmount(),
                appointment.getCurrency(),
                appointment.getStatus(),
                appointment.getBookingType(),
                appointment.getReason(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt()
        );
    }

    public static AppointmentHistoryResponse toResponse(AppointmentHistory history) {
        return new AppointmentHistoryResponse(
                history.getId(),
                history.getAppointment().getId(),
                history.getFromStatus(),
                history.getToStatus(),
                history.getAction(),
                history.getNote(),
                history.getChangedByUserId(),
                history.getPreviousDate(),
                history.getPreviousStartTime(),
                history.getNewDate(),
                history.getNewStartTime(),
                history.getChangedAt()
        );
    }

    public static PaymentProofResponse toResponse(PaymentProof proof) {
        return new PaymentProofResponse(
                proof.getId(),
                proof.getAppointment().getId(),
                proof.getUploadedByUserId(),
                proof.getOriginalFilename(),
                proof.getContentType(),
                proof.getFileSize(),
                proof.getStatus(),
                proof.getReviewNote(),
                proof.getReviewedByUserId(),
                proof.getUploadedAt(),
                proof.getReviewedAt()
        );
    }
}
