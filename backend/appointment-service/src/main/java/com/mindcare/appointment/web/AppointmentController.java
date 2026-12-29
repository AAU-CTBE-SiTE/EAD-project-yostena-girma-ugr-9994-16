package com.mindcare.appointment.web;

import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.BookingType;
import com.mindcare.appointment.dto.AppointmentHistoryResponse;
import com.mindcare.appointment.dto.AppointmentResponse;
import com.mindcare.appointment.dto.AvailableSlotResponse;
import com.mindcare.appointment.dto.BookAppointmentRequest;
import com.mindcare.appointment.dto.CancelAppointmentRequest;
import com.mindcare.appointment.dto.PaymentProofResponse;
import com.mindcare.appointment.dto.RescheduleAppointmentRequest;
import com.mindcare.appointment.dto.WalkInAppointmentRequest;
import com.mindcare.appointment.security.CurrentUser;
import com.mindcare.appointment.service.AppointmentService;
import com.mindcare.appointment.service.PaymentProofService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Appointments", description = "Appointment booking, confirmation, cancellation, and history")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final PaymentProofService paymentProofService;

    public AppointmentController(AppointmentService appointmentService, PaymentProofService paymentProofService) {
        this.appointmentService = appointmentService;
        this.paymentProofService = paymentProofService;
    }

    @GetMapping("/slots")
    @Operation(summary = "List open one-hour slots for a psychiatrist")
    public List<AvailableSlotResponse> slots(
            @RequestParam(name = "psychiatristId") Long psychiatristId,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.listAvailableSlots(psychiatristId, date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PATIENT')")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Request an online appointment as a patient")
    public AppointmentResponse book(@Valid @RequestBody BookAppointmentRequest request, Authentication authentication) {
        return appointmentService.bookOnline(request, CurrentUser.require(authentication), CurrentUser.bearerToken(authentication));
    }

    @PostMapping("/walk-in")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RECEPTIONIST')")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Create a walk-in appointment as a receptionist")
    public AppointmentResponse walkIn(@Valid @RequestBody WalkInAppointmentRequest request, Authentication authentication) {
        return appointmentService.bookWalkIn(request, CurrentUser.require(authentication), CurrentUser.bearerToken(authentication));
    }

    @GetMapping
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "List appointments with pagination and filters")
    public Page<AppointmentResponse> list(
            @RequestParam(name = "patientId", required = false) Long patientId,
            @RequestParam(name = "psychiatristId", required = false) Long psychiatristId,
            @RequestParam(name = "status", required = false) AppointmentStatus status,
            @RequestParam(name = "bookingType", required = false) BookingType bookingType,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication
    ) {
        return appointmentService.list(patientId, psychiatristId, status, bookingType, from, to, pageable, CurrentUser.require(authentication));
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Get one appointment")
    public AppointmentResponse get(@PathVariable("id") Long id, Authentication authentication) {
        return appointmentService.get(id, CurrentUser.require(authentication));
    }

    @GetMapping("/{id}/history")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "List appointment status history")
    public List<AppointmentHistoryResponse> history(@PathVariable("id") Long id, Authentication authentication) {
        return appointmentService.history(id, CurrentUser.require(authentication));
    }

    @GetMapping("/{id}/payments")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "List payment proofs for an appointment")
    public List<PaymentProofResponse> payments(@PathVariable("id") Long id, Authentication authentication) {
        return paymentProofService.listForAppointment(id, CurrentUser.require(authentication));
    }

    @PatchMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('RECEPTIONIST', 'ADMINISTRATOR')")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Confirm an appointment after payment verification")
    public AppointmentResponse confirm(@PathVariable("id") Long id, Authentication authentication) {
        return appointmentService.confirm(id, CurrentUser.require(authentication));
    }

    @PatchMapping("/{id}/cancel")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Cancel an appointment")
    public AppointmentResponse cancel(
            @PathVariable("id") Long id,
            @Valid @RequestBody(required = false) CancelAppointmentRequest request,
            Authentication authentication
    ) {
        return appointmentService.cancel(id, request, CurrentUser.require(authentication));
    }

    @PatchMapping("/{id}/reschedule")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Reschedule an appointment to another available slot")
    public AppointmentResponse reschedule(
            @PathVariable("id") Long id,
            @Valid @RequestBody RescheduleAppointmentRequest request,
            Authentication authentication
    ) {
        return appointmentService.reschedule(id, request, CurrentUser.require(authentication));
    }
}
