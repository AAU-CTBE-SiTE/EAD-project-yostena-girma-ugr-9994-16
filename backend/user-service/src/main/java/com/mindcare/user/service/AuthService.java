package com.mindcare.user.service;

import com.mindcare.user.domain.Role;
import com.mindcare.user.domain.RoleName;
import com.mindcare.user.domain.User;
import com.mindcare.user.dto.AuthResponse;
import com.mindcare.user.dto.LoginRequest;
import com.mindcare.user.dto.RegisterPatientRequest;
import com.mindcare.user.dto.UserResponse;
import com.mindcare.user.exception.ApiException;
import com.mindcare.user.mapper.UserMapper;
import com.mindcare.user.repository.UserRepository;
import com.mindcare.user.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleCatalogService roleCatalogService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            RoleCatalogService roleCatalogService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.roleCatalogService = roleCatalogService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse registerPatient(RegisterPatientRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered", "An account with this email already exists");
        }

        Role patientRole = roleCatalogService.requireRole(RoleName.PATIENT);
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhoneNumber(blankToNull(request.phoneNumber()));
        user.setActive(true);
        user.setRoles(new HashSet<>(Set.of(patientRole)));

        return UserMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials", "Email or password is incorrect"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials", "Email or password is incorrect");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Account disabled", "This account is deactivated");
        }

        return new AuthResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtService.getExpirationMs(),
                UserMapper.toResponse(user)
        );
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
