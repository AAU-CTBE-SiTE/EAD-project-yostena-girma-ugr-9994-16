package com.mindcare.appointment.dto;

import jakarta.validation.constraints.Size;

public record CancelAppointmentRequest(
        @Size(max = 500) String reason
) {
}
