package com.mindcare.appointment.dto;

public record PsychiatristView(
        Long id,
        Long userId,
        String firstName,
        String lastName,
        boolean active
) {
}
