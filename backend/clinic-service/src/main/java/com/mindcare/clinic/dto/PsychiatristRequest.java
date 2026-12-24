package com.mindcare.clinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record PsychiatristRequest(
        @NotNull Long userId,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Size(max = 60) String licenseNumber,
        @Size(max = 2000) String bio,
        @Size(max = 30) String phoneNumber,
        @NotEmpty Set<Long> specializationIds
) {
}
