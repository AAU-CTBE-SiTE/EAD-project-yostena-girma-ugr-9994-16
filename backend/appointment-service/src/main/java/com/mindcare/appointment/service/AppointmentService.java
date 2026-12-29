package com.mindcare.appointment.service;

import com.mindcare.appointment.client.ClinicDirectoryClient;
import com.mindcare.appointment.client.UserDirectoryClient;
import com.mindcare.appointment.config.AppointmentProperties;
import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.BookingType;
import com.mindcare.appointment.dto.AppointmentHistoryResponse;
import com.mindcare.appointment.dto.AppointmentResponse;
import com.mindcare.appointment.dto.AvailableSlotResponse;
import com.mindcare.appointment.dto.BookAppointmentRequest;
import com.mindcare.appointment.dto.CancelAppointmentRequest;
import com.mindcare.appointment.dto.ClinicTimeSlotView;
import com.mindcare.appointment.dto.ConsultationFeeView;
import com.mindcare.appointment.dto.PsychiatristView;
import com.mindcare.appointment.dto.RescheduleAppointmentRequest;
import com.mindcare.appointment.dto.UserAccountView;
import com.mindcare.appointment.dto.WalkInAppointmentRequest;
import com.mindcare.appointment.exception.ApiException;
import com.mindcare.appointment.mapper.AppointmentMapper;
import com.mindcare.appointment.repository.AppointmentHistoryRepository;
import com.mindcare.appointment.repository.AppointmentRepository;
import com.mindcare.appointment.repository.AppointmentSpecifications;
import com.mindcare.appointment.security.AuthenticatedUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    private static final Set<AppointmentStatus> CLOSED_STATUSES = Set.of(AppointmentStatus.CANCELLED);

    private final AppointmentRepository appointmentRepository;
    private final AppointmentHistoryRepository appointmentHistoryRepository;
    private final AppointmentHistoryService appointmentHistoryService;
    private final ClinicDirectoryClient clinicDirectoryClient;
    private final UserDirectoryClient userDirectoryClient;
    private final AppointmentProperties appointmentProperties;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            AppointmentHistoryRepository appointmentHistoryRepository,
            AppointmentHistoryService appointmentHistoryService,
            ClinicDirectoryClient clinicDirectoryClient,
            UserDirectoryClient userDirectoryClient,
            AppointmentProperties appointmentProperties
    ) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentHistoryRepository = appointmentHistoryRepository;
        this.appointmentHistoryService = appointmentHistoryService;
        this.clinicDirectoryClient = clinicDirectoryClient;
        this.userDirectoryClient = userDirectoryClient;
        this.appointmentProperties = appointmentProperties;
    }

    @Transactional(readOnly = true)
    public List<AvailableSlotResponse> listAvailableSlots(Long psychiatristId, LocalDate date) {
        LocalDate slotDate = date == null ? LocalDate.now() : date;
        requireActivePsychiatrist(psychiatristId);
        Set<LocalTime> bookedStarts = appointmentRepository
                .findByPsychiatristIdAndAppointmentDateAndSlotLockIsNotNull(psychiatristId, slotDate)
                .stream()
                .map(Appointment::getStartTime)
                .collect(Collectors.toSet());
        return clinicDirectoryClient.listSlots(psychiatristId, slotDate).stream()
                .filter(slot -> !bookedStarts.contains(slot.startTime()))
                .map(slot -> new AvailableSlotResponse(
                        slot.psychiatristId(),
                        slot.date(),
                        slot.startTime(),
                        slot.endTime(),
                        slot.durationMinutes()
                ))
                .toList();
    }

    @Transactional
    public AppointmentResponse bookOnline(BookAppointmentRequest request, AuthenticatedUser actor, String bearerToken) {
        if (!actor.hasRole("PATIENT")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Only patients can request an online appointment");
        }
        UserAccountView patient = userDirectoryClient.getCurrentUser(bearerToken);
        requireActivePatient(patient);
        return AppointmentMapper.toResponse(createAppointment(
                patient.id(),
                request.psychiatristId(),
                request.appointmentDate(),
                request.startTime(),
                request.reason(),
                BookingType.ONLINE,
                actor.userId()
        ));
    }

    @Transactional
    public AppointmentResponse bookWalkIn(WalkInAppointmentRequest request, AuthenticatedUser actor, String bearerToken) {
        if (!actor.hasRole("RECEPTIONIST")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Only receptionists can create walk-in appointments");
        }
        UserAccountView patient = userDirectoryClient.getUser(request.patientId(), bearerToken);
        requireActivePatient(patient);
        return AppointmentMapper.toResponse(createAppointment(
                patient.id(),
                request.psychiatristId(),
                request.appointmentDate(),
                request.startTime(),
                request.reason(),
                BookingType.WALK_IN,
                actor.userId()
        ));
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> list(
            Long patientId,
            Long psychiatristId,
            AppointmentStatus status,
            BookingType bookingType,
            LocalDate from,
            LocalDate to,
            Pageable pageable,
            AuthenticatedUser actor
    ) {
        Long scopedPatientId = patientId;
        Long scopedPsychiatristUserId = null;
        if (actor.hasRole("PATIENT") && !isStaff(actor)) {
            scopedPatientId = actor.userId();
        } else if (actor.hasRole("PSYCHIATRIST") && !actor.hasRole("RECEPTIONIST") && !actor.hasRole("ADMINISTRATOR")) {
            scopedPsychiatristUserId = actor.userId();
        } else if (!isStaff(actor) && !actor.hasRole("PSYCHIATRIST")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "You cannot list appointments");
        }
        return appointmentRepository.findAll(
                        AppointmentSpecifications.withFilters(
                                scopedPatientId,
                                psychiatristId,
                                scopedPsychiatristUserId,
                                status,
                                bookingType,
                                from,
                                to
                        ),
                        pageable
                )
                .map(AppointmentMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(Long id, AuthenticatedUser actor) {
        return AppointmentMapper.toResponse(requireVisible(id, actor));
    }

    @Transactional(readOnly = true)
    public List<AppointmentHistoryResponse> history(Long id, AuthenticatedUser actor) {
        requireVisible(id, actor);
        return appointmentHistoryRepository.findByAppointmentIdOrderByChangedAtAsc(id).stream()
                .map(AppointmentMapper::toResponse)
                .toList();
    }

    @Transactional
    public AppointmentResponse confirm(Long id, AuthenticatedUser actor) {
        requireStaff(actor);
        Appointment appointment = require(id);
        if (appointment.getStatus() != AppointmentStatus.PAYMENT_VERIFIED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot confirm", "An appointment can be confirmed only after payment verification");
        }
        AppointmentStatus previous = appointment.getStatus();
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        Appointment saved = appointmentRepository.save(appointment);
        appointmentHistoryService.record(saved, previous, saved.getStatus(), "CONFIRMED", "Appointment confirmed after payment verification", actor.userId());
        return AppointmentMapper.toResponse(saved);
    }

    @Transactional
    public AppointmentResponse cancel(Long id, CancelAppointmentRequest request, AuthenticatedUser actor) {
        Appointment appointment = requireVisible(id, actor);
        requireCanChangeSchedule(appointment, actor);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Already cancelled", "This appointment is already cancelled");
        }
        AppointmentStatus previous = appointment.getStatus();
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.releaseSlot();
        Appointment saved = appointmentRepository.save(appointment);
        String note = request == null || request.reason() == null || request.reason().isBlank()
                ? "Appointment cancelled"
                : request.reason().trim();
        appointmentHistoryService.record(saved, previous, saved.getStatus(), "CANCELLED", note, actor.userId());
        return AppointmentMapper.toResponse(saved);
    }

    @Transactional
    public AppointmentResponse reschedule(Long id, RescheduleAppointmentRequest request, AuthenticatedUser actor) {
        Appointment appointment = requireVisible(id, actor);
        requireCanChangeSchedule(appointment, actor);
        if (CLOSED_STATUSES.contains(appointment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot reschedule", "A cancelled appointment cannot be rescheduled");
        }
        ClinicTimeSlotView slot = requireOpenSlot(appointment.getPsychiatristId(), request.appointmentDate(), request.startTime(), appointment.getId());
        LocalDate previousDate = appointment.getAppointmentDate();
        LocalTime previousStart = appointment.getStartTime();
        AppointmentStatus previousStatus = appointment.getStatus();
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(slot.startTime());
        appointment.setEndTime(slot.endTime());
        appointment.setDurationMinutes(slot.durationMinutes());
        appointment.occupySlot();
        if (appointment.getStatus() == AppointmentStatus.REQUIRES_RESCHEDULING) {
            appointment.setStatus(AppointmentStatus.CONFIRMED);
        }
        try {
            Appointment saved = appointmentRepository.saveAndFlush(appointment);
            String note = request.reason() == null || request.reason().isBlank() ? "Appointment rescheduled" : request.reason().trim();
            appointmentHistoryService.record(
                    saved,
                    previousStatus,
                    saved.getStatus(),
                    "RESCHEDULED",
                    note,
                    actor.userId(),
                    previousDate,
                    previousStart,
                    saved.getAppointmentDate(),
                    saved.getStartTime()
            );
            return AppointmentMapper.toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot unavailable", "This psychiatrist already has an appointment at the selected time");
        }
    }

    @Transactional
    public Appointment require(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found", "No appointment exists with id " + id));
    }

    public Appointment requireVisible(Long id, AuthenticatedUser actor) {
        Appointment appointment = require(id);
        if (isStaff(actor)) {
            return appointment;
        }
        if (actor.hasRole("PATIENT") && appointment.getPatientId().equals(actor.userId())) {
            return appointment;
        }
        if (actor.hasRole("PSYCHIATRIST") && appointment.getPsychiatristUserId().equals(actor.userId())) {
            return appointment;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "You cannot access this appointment");
    }

    private Appointment createAppointment(
            Long patientId,
            Long psychiatristId,
            LocalDate date,
            LocalTime startTime,
            String reason,
            BookingType bookingType,
            Long actorUserId
    ) {
        PsychiatristView psychiatrist = requireActivePsychiatrist(psychiatristId);
        ClinicTimeSlotView slot = requireOpenSlot(psychiatristId, date, startTime, null);
        ConsultationFeeView fee = clinicDirectoryClient.getCurrentFee(psychiatristId);
        int duration = fee.durationMinutes() > 0 ? fee.durationMinutes() : appointmentProperties.getDurationMinutes();

        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setPsychiatristId(psychiatrist.id());
        appointment.setPsychiatristUserId(psychiatrist.userId());
        appointment.setAppointmentDate(date);
        appointment.setStartTime(slot.startTime());
        appointment.setEndTime(slot.endTime() == null ? startTime.plusMinutes(duration) : slot.endTime());
        appointment.setDurationMinutes(duration);
        appointment.setFeeAmount(fee.amount());
        appointment.setCurrency(fee.currency() == null ? "ETB" : fee.currency());
        appointment.setStatus(AppointmentStatus.PENDING_PAYMENT);
        appointment.setBookingType(bookingType);
        appointment.setReason(blankToNull(reason));
        appointment.occupySlot();
        try {
            Appointment saved = appointmentRepository.saveAndFlush(appointment);
            appointmentHistoryService.record(saved, null, saved.getStatus(), "BOOKED", "Appointment requested and waiting for payment proof", actorUserId);
            return saved;
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "Slot unavailable", "This psychiatrist already has an appointment at the selected time");
        }
    }

    private ClinicTimeSlotView requireOpenSlot(Long psychiatristId, LocalDate date, LocalTime startTime, Long ignoreAppointmentId) {
        ClinicTimeSlotView slot = clinicDirectoryClient.listSlots(psychiatristId, date).stream()
                .filter(candidate -> startTime.equals(candidate.startTime()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid slot", "The selected time is not an available one-hour consultation slot"));
        appointmentRepository.findBySlotLock(Appointment.slotKey(psychiatristId, date, startTime))
                .filter(existing -> ignoreAppointmentId == null || !existing.getId().equals(ignoreAppointmentId))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Slot unavailable", "This psychiatrist already has an appointment at the selected time");
                });
        return slot;
    }

    private PsychiatristView requireActivePsychiatrist(Long psychiatristId) {
        PsychiatristView psychiatrist = clinicDirectoryClient.getPsychiatrist(psychiatristId);
        if (!psychiatrist.active()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Inactive psychiatrist", "This psychiatrist is not currently available for booking");
        }
        return psychiatrist;
    }

    private void requireActivePatient(UserAccountView patient) {
        if (!patient.active()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Inactive account", "The patient account is deactivated");
        }
        if (patient.roles() == null || !patient.roles().contains("PATIENT")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid account", "Appointments can be booked only for a patient account");
        }
    }

    private void requireCanChangeSchedule(Appointment appointment, AuthenticatedUser actor) {
        if (isStaff(actor)) {
            return;
        }
        if (actor.hasRole("PATIENT") && appointment.getPatientId().equals(actor.userId())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Only the patient or clinic staff can cancel or reschedule this appointment");
    }

    private boolean isStaff(AuthenticatedUser actor) {
        return actor.hasRole("RECEPTIONIST") || actor.hasRole("ADMINISTRATOR");
    }

    private void requireStaff(AuthenticatedUser actor) {
        if (!isStaff(actor)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Only receptionists or administrators can perform this action");
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
