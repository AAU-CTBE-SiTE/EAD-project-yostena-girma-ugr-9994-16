package com.mindcare.clinic.dto;

public record ClinicInformationResponse(
        String name,
        String description,
        String address,
        String city,
        String phoneNumber,
        String email,
        String openingHours
) {
}
