package com.mindcare.user.service;

import com.mindcare.user.domain.Role;
import com.mindcare.user.domain.RoleName;
import com.mindcare.user.domain.User;
import com.mindcare.user.dto.AuthResponse;
import com.mindcare.user.dto.LoginRequest;
import com.mindcare.user.dto.RegisterPatientRequest;
import com.mindcare.user.dto.UserResponse;
import com.mindcare.user.exception.ApiException;
import com.mindcare.user.repository.UserRepository;
import com.mindcare.user.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleCatalogService roleCatalogService;
    @Mock
    private JwtService jwtService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleCatalogService, passwordEncoder, jwtService);
    }

    @Test
    void registerPatientHashesPasswordWithBcryptAndAssignsPatientRole() {
        Role patientRole = new Role(RoleName.PATIENT);
        when(userRepository.existsByEmailIgnoreCase("patient@mindcare.local")).thenReturn(false);
        when(roleCatalogService.requireRole(RoleName.PATIENT)).thenReturn(patientRole);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            return user;
        });

        UserResponse response = authService.registerPatient(new RegisterPatientRequest(
                "Hana",
                "Bekele",
                "Patient@MindCare.local",
                "Password1",
                "0911000000"
        ));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals("patient@mindcare.local", saved.getEmail());
        assertTrue(saved.getPasswordHash().startsWith("$2"));
        assertTrue(passwordEncoder.matches("Password1", saved.getPasswordHash()));
        assertFalse(saved.getPasswordHash().contains("Password1"));
        assertEquals(Set.of(RoleName.PATIENT), response.roles());
    }

    @Test
    void registerPatientRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("patient@mindcare.local")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () -> authService.registerPatient(
                new RegisterPatientRequest("Hana", "Bekele", "patient@mindcare.local", "Password1", null)
        ));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsTokenWhenPasswordMatches() {
        User user = activePatient("patient@mindcare.local", "Password1");
        when(userRepository.findByEmailIgnoreCase("patient@mindcare.local")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(new LoginRequest("patient@mindcare.local", "Password1"));

        assertEquals("jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("patient@mindcare.local", response.user().email());
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = activePatient("patient@mindcare.local", "Password1");
        when(userRepository.findByEmailIgnoreCase("patient@mindcare.local")).thenReturn(Optional.of(user));

        ApiException exception = assertThrows(ApiException.class, () ->
                authService.login(new LoginRequest("patient@mindcare.local", "WrongPass"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
    }

    @Test
    void loginRejectsDeactivatedAccount() {
        User user = activePatient("patient@mindcare.local", "Password1");
        user.setActive(false);
        when(userRepository.findByEmailIgnoreCase("patient@mindcare.local")).thenReturn(Optional.of(user));

        ApiException exception = assertThrows(ApiException.class, () ->
                authService.login(new LoginRequest("patient@mindcare.local", "Password1"))
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    private User activePatient(String email, String rawPassword) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setFirstName("Hana");
        user.setLastName("Bekele");
        user.setActive(true);
        user.setRoles(Set.of(new Role(RoleName.PATIENT)));
        return user;
    }
}
