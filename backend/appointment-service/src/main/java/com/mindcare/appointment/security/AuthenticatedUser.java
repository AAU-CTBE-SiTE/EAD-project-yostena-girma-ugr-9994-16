package com.mindcare.appointment.security;

import java.util.Set;

public record AuthenticatedUser(
        Long userId,
        String email,
        Set<String> roles
) {
    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
