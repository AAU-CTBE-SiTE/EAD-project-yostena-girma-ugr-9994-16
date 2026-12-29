package com.mindcare.appointment.service;

import com.mindcare.appointment.client.ClinicDirectoryClient;
import com.mindcare.appointment.client.UserDirectoryClient;
import com.mindcare.appointment.config.AppointmentProperties;
import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.BookingType;
import com.mindcare.appointment.dto.BookAppointmentRequest;
import com.mindcare.appointment.dto.ClinicTimeSlotView;
import com.mindcare.appointment.dto.ConsultationFeeView;
import com.mindcare.appointment.dto.PsychiatristView;
import com.mindcare.appointment.dto.UserAccountView;
import com.mindcare.appointment.exception.ApiException;
import com.mindcare.appointment.repository.AppointmentHistoryRepository;
import com.mindcare.appointment.repository.AppointmentRepository;
import com.mindcare.appointment.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private AppointmentHistoryRepository appointmentHistoryRepository;
    @Mock
    private AppointmentHistoryService appointmentHistoryService;
    @Mock
    private ClinicDirectoryClient clinicDirectoryClient;
    @Mock
    private UserDirectoryClient userDirectoryClient;

    private AppointmentService appointmentService;
    private final AuthenticatedUser patient = new AuthenticatedUser(2L, "hana@mindcare.local", Set.of("PATIENT"));
    private final LocalDate date = LocalDate.now().plusDays(2);

    @BeforeEach
    void setUp() {
        AppointmentProperties properties = new AppointmentProperties();
        appointmentService = new AppointmentService(
                appointmentRepository,
                appointmentHistoryRepository,
                appointmentHistoryService,
                clinicDirectoryClient,
                userDirectoryClient,
                properties
        );
    }

    @Test
    void bookOnlineCreatesPendingAppointment() {
        when(userDirectoryClient.getCurrentUser("token")).thenReturn(
                new UserAccountView(2L, "hana@mindcare.local", "Hana", "Bekele", true, Set.of("PATIENT"))
        );
        when(clinicDirectoryClient.getPsychiatrist(1L)).thenReturn(new PsychiatristView(1L, 7L, "Selam", "Tadesse", true));
        when(clinicDirectoryClient.listSlots(1L, date)).thenReturn(List.of(
                new ClinicTimeSlotView(1L, date, LocalTime.of(9, 0), LocalTime.of(10, 0), 60)
        ));
        when(clinicDirectoryClient.getCurrentFee(1L)).thenReturn(
                new ConsultationFeeView(1L, null, new BigDecimal("1500.00"), "ETB", 60, true)
        );
        when(appointmentRepository.findBySlotLock(any())).thenReturn(Optional.empty());
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment appointment = invocation.getArgument(0);
            return appointment;
        });

        var response = appointmentService.bookOnline(
                new BookAppointmentRequest(1L, date, LocalTime.of(9, 0), "First visit"),
                patient,
                "token"
        );

        assertEquals(AppointmentStatus.PENDING_PAYMENT, response.status());
        assertEquals(BookingType.ONLINE, response.bookingType());
        assertEquals(LocalTime.of(10, 0), response.endTime());
    }

    @Test
    void bookOnlineRejectsTakenSlot() {
        when(userDirectoryClient.getCurrentUser("token")).thenReturn(
                new UserAccountView(2L, "hana@mindcare.local", "Hana", "Bekele", true, Set.of("PATIENT"))
        );
        when(clinicDirectoryClient.getPsychiatrist(1L)).thenReturn(new PsychiatristView(1L, 7L, "Selam", "Tadesse", true));
        when(clinicDirectoryClient.listSlots(1L, date)).thenReturn(List.of(
                new ClinicTimeSlotView(1L, date, LocalTime.of(9, 0), LocalTime.of(10, 0), 60)
        ));
        Appointment existing = new Appointment();
        existing.setPatientId(8L);
        when(appointmentRepository.findBySlotLock(Appointment.slotKey(1L, date, LocalTime.of(9, 0))))
                .thenReturn(Optional.of(existing));

        ApiException exception = assertThrows(ApiException.class, () -> appointmentService.bookOnline(
                new BookAppointmentRequest(1L, date, LocalTime.of(9, 0), null),
                patient,
                "token"
        ));
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }
}
