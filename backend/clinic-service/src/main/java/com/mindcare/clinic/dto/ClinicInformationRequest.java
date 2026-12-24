package com.mindcare.clinic.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClinicInformationRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 200) String address,
        @NotBlank @Size(max = 80) String city,
        @NotBlank @Size(max = 30) String phoneNumber,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(max = 200) String openingHours
) {
}
