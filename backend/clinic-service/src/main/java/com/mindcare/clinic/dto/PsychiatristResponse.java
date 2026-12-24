package com.mindcare.clinic.dto;

import java.util.Set;

public record PsychiatristResponse(
        Long id,
        Long userId,
        String firstName,
        String lastName,
        String licenseNumber,
        String bio,
        String phoneNumber,
        boolean active,
        Set<SpecializationResponse> specializations
) {
}
