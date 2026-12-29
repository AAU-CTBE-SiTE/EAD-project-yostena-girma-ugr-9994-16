package com.mindcare.appointment.security;

import com.mindcare.appointment.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedUser require(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized", "Authentication is required");
        }
        return user;
    }

    public static String bearerToken(Authentication authentication) {
        if (authentication == null || authentication.getCredentials() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized", "Authentication is required");
        }
        return authentication.getCredentials().toString();
    }
}
