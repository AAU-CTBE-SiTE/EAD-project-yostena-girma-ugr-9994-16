package com.mindcare.user.dto;

import com.mindcare.user.domain.RoleName;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateUserRolesRequest(
        @NotEmpty Set<RoleName> roles
) {
}
