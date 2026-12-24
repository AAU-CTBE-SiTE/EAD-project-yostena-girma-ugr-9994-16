package com.mindcare.clinic.service;

import com.mindcare.clinic.client.UserDirectoryClient;
import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.domain.Specialization;
import com.mindcare.clinic.dto.PsychiatristRequest;
import com.mindcare.clinic.dto.PsychiatristResponse;
import com.mindcare.clinic.dto.UserAccountView;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.repository.PsychiatristRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PsychiatristServiceTest {

    @Mock
    private PsychiatristRepository psychiatristRepository;
    @Mock
    private SpecializationService specializationService;
    @Mock
    private UserDirectoryClient userDirectoryClient;

    private PsychiatristService psychiatristService;

    @BeforeEach
    void setUp() {
        psychiatristService = new PsychiatristService(psychiatristRepository, specializationService, userDirectoryClient);
    }

    @Test
    void createProfileRequiresPsychiatristRoleOnLinkedAccount() {
        when(psychiatristRepository.existsByUserId(4L)).thenReturn(false);
        when(psychiatristRepository.existsByLicenseNumberIgnoreCase("PSY-200")).thenReturn(false);
        when(userDirectoryClient.getUser(4L, "token")).thenReturn(
                new UserAccountView(4L, "patient@mindcare.local", "Hana", "Bekele", true, Set.of("PATIENT"))
        );

        ApiException exception = assertThrows(ApiException.class, () -> psychiatristService.create(
                new PsychiatristRequest(4L, "Hana", "Bekele", "PSY-200", "Bio", null, Set.of(1L)),
                "token"
        ));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void createProfileStoresUserServiceReference() {
        Specialization specialization = new Specialization();
        specialization.setName("Adult Psychiatry");
        when(psychiatristRepository.existsByUserId(8L)).thenReturn(false);
        when(psychiatristRepository.existsByLicenseNumberIgnoreCase("PSY-201")).thenReturn(false);
        when(userDirectoryClient.getUser(8L, "token")).thenReturn(
                new UserAccountView(8L, "doctor@mindcare.local", "Selam", "Tadesse", true, Set.of("PSYCHIATRIST"))
        );
        when(specializationService.requireAll(Set.of(1L))).thenReturn(Set.of(specialization));
        when(psychiatristRepository.save(any(Psychiatrist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PsychiatristResponse response = psychiatristService.create(
                new PsychiatristRequest(8L, "Selam", "Tadesse", "PSY-201", "Adult psychiatrist", "0911223344", Set.of(1L)),
                "token"
        );

        assertEquals(8L, response.userId());
        assertEquals("PSY-201", response.licenseNumber());
        assertEquals(1, response.specializations().size());
    }
}
