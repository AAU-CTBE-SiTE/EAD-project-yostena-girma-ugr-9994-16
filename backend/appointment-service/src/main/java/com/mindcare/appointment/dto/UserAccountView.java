package com.mindcare.appointment.dto;

import java.util.Set;

public record UserAccountView(
        Long id,
        String email,
        String firstName,
        String lastName,
        boolean active,
        Set<String> roles
) {
}
