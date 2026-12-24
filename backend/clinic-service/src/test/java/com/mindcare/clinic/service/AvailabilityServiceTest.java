package com.mindcare.clinic.service;

import com.mindcare.clinic.config.AppointmentProperties;
import com.mindcare.clinic.domain.Availability;
import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.dto.AvailabilityRequest;
import com.mindcare.clinic.dto.TimeSlotResponse;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.repository.AvailabilityRepository;
import com.mindcare.clinic.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock
    private AvailabilityRepository availabilityRepository;
    @Mock
    private PsychiatristService psychiatristService;

    private AvailabilityService availabilityService;
    private Psychiatrist psychiatrist;

    @BeforeEach
    void setUp() {
        AppointmentProperties properties = new AppointmentProperties();
        properties.setDurationMinutes(60);
        availabilityService = new AvailabilityService(availabilityRepository, psychiatristService, properties);
        psychiatrist = new Psychiatrist();
        psychiatrist.setUserId(9L);
        psychiatrist.setFirstName("Selam");
        psychiatrist.setLastName("Tadesse");
        psychiatrist.setLicenseNumber("PSY-100");
        psychiatrist.setActive(true);
    }

    @Test
    void listSlotsSplitsAvailabilityIntoOneHourConsultations() {
        Availability availability = window(LocalTime.of(9, 0), LocalTime.of(12, 0));
        when(psychiatristService.require(1L)).thenReturn(psychiatrist);
        when(availabilityRepository.findByPsychiatristIdAndAvailableDateOrderByStartTimeAsc(1L, LocalDate.of(2026, 12, 28)))
                .thenReturn(List.of(availability));

        List<TimeSlotResponse> slots = availabilityService.listSlots(1L, LocalDate.of(2026, 12, 28));

        assertEquals(3, slots.size());
        assertEquals(LocalTime.of(9, 0), slots.get(0).startTime());
        assertEquals(LocalTime.of(10, 0), slots.get(0).endTime());
        assertEquals(LocalTime.of(11, 0), slots.get(2).startTime());
        assertEquals(60, slots.get(0).durationMinutes());
    }

    @Test
    void createRejectsWindowThatIsNotAMultipleOfOneHour() {
        when(psychiatristService.require(1L)).thenReturn(psychiatrist);
        AuthenticatedUser admin = new AuthenticatedUser(1L, "admin@mindcare.local", Set.of("ADMINISTRATOR"));

        ApiException exception = assertThrows(ApiException.class, () -> availabilityService.create(
                new AvailabilityRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0), LocalTime.of(10, 30)),
                admin
        ));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void createRejectsOverlappingAvailability() {
        when(psychiatristService.require(1L)).thenReturn(psychiatrist);
        when(availabilityRepository.findByPsychiatristIdAndAvailableDateOrderByStartTimeAsc(any(), any()))
                .thenReturn(List.of(window(LocalTime.of(9, 0), LocalTime.of(12, 0))));
        AuthenticatedUser admin = new AuthenticatedUser(1L, "admin@mindcare.local", Set.of("ADMINISTRATOR"));

        ApiException exception = assertThrows(ApiException.class, () -> availabilityService.create(
                new AvailabilityRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(11, 0), LocalTime.of(13, 0)),
                admin
        ));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    private Availability window(LocalTime start, LocalTime end) {
        Availability availability = new Availability();
        availability.setPsychiatrist(psychiatrist);
        availability.setAvailableDate(LocalDate.of(2026, 12, 28));
        availability.setStartTime(start);
        availability.setEndTime(end);
        return availability;
    }
}
