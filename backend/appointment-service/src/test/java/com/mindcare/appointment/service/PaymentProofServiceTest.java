package com.mindcare.appointment.service;

import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.PaymentProof;
import com.mindcare.appointment.domain.PaymentProofStatus;
import com.mindcare.appointment.dto.PaymentReviewRequest;
import com.mindcare.appointment.exception.ApiException;
import com.mindcare.appointment.repository.AppointmentRepository;
import com.mindcare.appointment.repository.PaymentProofRepository;
import com.mindcare.appointment.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentProofServiceTest {

    @Mock
    private PaymentProofRepository paymentProofRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private AppointmentService appointmentService;
    @Mock
    private AppointmentHistoryService appointmentHistoryService;
    @Mock
    private PaymentProofStorage paymentProofStorage;

    private PaymentProofService paymentProofService;
    private final AuthenticatedUser receptionist = new AuthenticatedUser(4L, "marta@mindcare.local", Set.of("RECEPTIONIST"));

    @BeforeEach
    void setUp() {
        paymentProofService = new PaymentProofService(
                paymentProofRepository,
                appointmentRepository,
                appointmentService,
                appointmentHistoryService,
                paymentProofStorage
        );
    }

    @Test
    void verifyMarksPaymentAndAppointmentAsVerified() {
        Appointment appointment = new Appointment();
        appointment.setStatus(AppointmentStatus.PAYMENT_SUBMITTED);
        PaymentProof proof = new PaymentProof();
        proof.setAppointment(appointment);
        proof.setStatus(PaymentProofStatus.SUBMITTED);
        when(paymentProofRepository.findById(9L)).thenReturn(Optional.of(proof));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);
        when(paymentProofRepository.save(proof)).thenReturn(proof);

        var response = paymentProofService.verify(9L, new PaymentReviewRequest("Paid"), receptionist);

        assertEquals(PaymentProofStatus.VERIFIED, response.status());
        assertEquals(AppointmentStatus.PAYMENT_VERIFIED, appointment.getStatus());
    }

    @Test
    void patientCannotVerifyPayment() {
        AuthenticatedUser patient = new AuthenticatedUser(2L, "hana@mindcare.local", Set.of("PATIENT"));
        ApiException exception = assertThrows(ApiException.class, () ->
                paymentProofService.verify(9L, new PaymentReviewRequest("Paid"), patient)
        );
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }
}
