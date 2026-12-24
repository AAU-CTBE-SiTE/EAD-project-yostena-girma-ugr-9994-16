package com.mindcare.clinic.dto;

import jakarta.validation.constraints.NotNull;

public record UpdatePsychiatristStatusRequest(
        @NotNull Boolean active
) {
}
