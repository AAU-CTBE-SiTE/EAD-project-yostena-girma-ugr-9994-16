package com.mindcare.user.dto;

import com.mindcare.user.domain.RoleName;

import java.time.Instant;
import java.util.Set;

public record UserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phoneNumber,
        boolean active,
        Set<RoleName> roles,
        Instant createdAt
) {
}
