package com.mindcare.user.service;

import com.mindcare.user.domain.Role;
import com.mindcare.user.domain.RoleName;
import com.mindcare.user.domain.User;
import com.mindcare.user.dto.CreateStaffRequest;
import com.mindcare.user.dto.UpdateUserRolesRequest;
import com.mindcare.user.dto.UpdateUserStatusRequest;
import com.mindcare.user.dto.UserResponse;
import com.mindcare.user.exception.ApiException;
import com.mindcare.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleCatalogService roleCatalogService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private UserAccountService userAccountService;

    @BeforeEach
    void setUp() {
        userAccountService = new UserAccountService(userRepository, roleCatalogService, passwordEncoder);
    }

    @Test
    void createStaffAccountHashesPasswordAndAssignsRequestedRole() {
        when(userRepository.existsByEmailIgnoreCase("reception@mindcare.local")).thenReturn(false);
        when(roleCatalogService.staffRoles()).thenReturn(Set.of(RoleName.RECEPTIONIST, RoleName.PSYCHIATRIST, RoleName.ADMINISTRATOR, RoleName.PATIENT));
        when(roleCatalogService.requireRole(RoleName.RECEPTIONIST)).thenReturn(new Role(RoleName.RECEPTIONIST));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userAccountService.createAccount(new CreateStaffRequest(
                "Marta",
                "Ali",
                "reception@mindcare.local",
                "StaffPass1",
                null,
                RoleName.RECEPTIONIST
        ));

        assertEquals(Set.of(RoleName.RECEPTIONIST), response.roles());
        assertTrue(response.active());
    }

    @Test
    void updateRolesReplacesExistingRoles() {
        User user = existingUser();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(roleCatalogService.requireRoles(Set.of(RoleName.PSYCHIATRIST))).thenReturn(Set.of(new Role(RoleName.PSYCHIATRIST)));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userAccountService.updateRoles(5L, new UpdateUserRolesRequest(Set.of(RoleName.PSYCHIATRIST)));

        assertEquals(Set.of(RoleName.PSYCHIATRIST), response.roles());
    }

    @Test
    void deactivateAccountUpdatesStatus() {
        User user = existingUser();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userAccountService.updateStatus(
                5L,
                new UpdateUserStatusRequest(false),
                "admin@mindcare.local"
        );

        assertFalse(response.active());
    }

    @Test
    void cannotDeactivateOwnAccount() {
        User user = existingUser();
        user.setEmail("admin@mindcare.local");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        ApiException exception = assertThrows(ApiException.class, () ->
                userAccountService.updateStatus(1L, new UpdateUserStatusRequest(false), "admin@mindcare.local")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    private User existingUser() {
        User user = new User();
        user.setEmail("reception@mindcare.local");
        user.setFirstName("Marta");
        user.setLastName("Ali");
        user.setActive(true);
        user.setRoles(Set.of(new Role(RoleName.RECEPTIONIST)));
        return user;
    }
}
