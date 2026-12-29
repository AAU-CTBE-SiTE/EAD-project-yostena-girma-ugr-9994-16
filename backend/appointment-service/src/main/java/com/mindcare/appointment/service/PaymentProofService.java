package com.mindcare.appointment.service;

import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.domain.PaymentProof;
import com.mindcare.appointment.domain.PaymentProofStatus;
import com.mindcare.appointment.dto.PaymentProofResponse;
import com.mindcare.appointment.dto.PaymentReviewRequest;
import com.mindcare.appointment.exception.ApiException;
import com.mindcare.appointment.mapper.AppointmentMapper;
import com.mindcare.appointment.repository.AppointmentRepository;
import com.mindcare.appointment.repository.PaymentProofRepository;
import com.mindcare.appointment.security.AuthenticatedUser;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@Service
public class PaymentProofService {

    private final PaymentProofRepository paymentProofRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentService appointmentService;
    private final AppointmentHistoryService appointmentHistoryService;
    private final PaymentProofStorage paymentProofStorage;

    public PaymentProofService(
            PaymentProofRepository paymentProofRepository,
            AppointmentRepository appointmentRepository,
            AppointmentService appointmentService,
            AppointmentHistoryService appointmentHistoryService,
            PaymentProofStorage paymentProofStorage
    ) {
        this.paymentProofRepository = paymentProofRepository;
        this.appointmentRepository = appointmentRepository;
        this.appointmentService = appointmentService;
        this.appointmentHistoryService = appointmentHistoryService;
        this.paymentProofStorage = paymentProofStorage;
    }

    @Transactional
    public PaymentProofResponse upload(Long appointmentId, MultipartFile file, AuthenticatedUser actor) {
        Appointment appointment = appointmentService.require(appointmentId);
        requireCanUpload(appointment, actor);
        if (appointment.getStatus() != AppointmentStatus.PENDING_PAYMENT
                && appointment.getStatus() != AppointmentStatus.PAYMENT_REJECTED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot upload", "Payment proof can be uploaded only while the appointment is waiting for payment");
        }

        PaymentProofStorage.StoredPaymentFile stored = paymentProofStorage.store(appointmentId, file);
        PaymentProof proof = new PaymentProof();
        proof.setAppointment(appointment);
        proof.setUploadedByUserId(actor.userId());
        proof.setOriginalFilename(stored.originalFilename());
        proof.setStoredFilename(stored.storedFilename());
        proof.setContentType(stored.contentType());
        proof.setFileSize(stored.fileSize());
        proof.setStatus(PaymentProofStatus.SUBMITTED);

        AppointmentStatus previous = appointment.getStatus();
        appointment.setStatus(AppointmentStatus.PAYMENT_SUBMITTED);
        appointmentRepository.save(appointment);
        PaymentProof saved = paymentProofRepository.save(proof);
        appointmentHistoryService.record(
                appointment,
                previous,
                appointment.getStatus(),
                "PAYMENT_SUBMITTED",
                "Payment proof uploaded and waiting for receptionist verification",
                actor.userId()
        );
        return AppointmentMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<PaymentProofResponse> list(PaymentProofStatus status, Pageable pageable, AuthenticatedUser actor) {
        requireStaff(actor);
        Page<PaymentProof> page = status == null
                ? paymentProofRepository.findAll(pageable)
                : paymentProofRepository.findByStatus(status, pageable);
        return page.map(AppointmentMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<PaymentProofResponse> listForAppointment(Long appointmentId, AuthenticatedUser actor) {
        Appointment appointment = appointmentService.require(appointmentId);
        requireCanViewPayment(appointment, actor);
        return paymentProofRepository.findByAppointmentIdOrderByUploadedAtDesc(appointmentId).stream()
                .map(AppointmentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentProofResponse get(Long id, AuthenticatedUser actor) {
        return AppointmentMapper.toResponse(requireVisible(id, actor));
    }

    @Transactional(readOnly = true)
    public PaymentFile download(Long id, AuthenticatedUser actor) {
        PaymentProof proof = requireVisible(id, actor);
        Resource resource = new FileSystemResource(paymentProofStorage.resolve(proof.getAppointment().getId(), proof.getStoredFilename()));
        return new PaymentFile(resource, proof.getContentType(), proof.getOriginalFilename());
    }

    @Transactional
    public PaymentProofResponse verify(Long id, PaymentReviewRequest request, AuthenticatedUser actor) {
        return review(id, request, actor, PaymentProofStatus.VERIFIED, AppointmentStatus.PAYMENT_VERIFIED, "PAYMENT_VERIFIED");
    }

    @Transactional
    public PaymentProofResponse reject(Long id, PaymentReviewRequest request, AuthenticatedUser actor) {
        return review(id, request, actor, PaymentProofStatus.REJECTED, AppointmentStatus.PAYMENT_REJECTED, "PAYMENT_REJECTED");
    }

    private PaymentProofResponse review(
            Long id,
            PaymentReviewRequest request,
            AuthenticatedUser actor,
            PaymentProofStatus proofStatus,
            AppointmentStatus appointmentStatus,
            String action
    ) {
        requireStaff(actor);
        PaymentProof proof = paymentProofRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof not found", "No payment proof exists with id " + id));
        if (proof.getStatus() != PaymentProofStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.CONFLICT, "Already reviewed", "This payment proof has already been reviewed");
        }
        Appointment appointment = proof.getAppointment();
        if (appointment.getStatus() != AppointmentStatus.PAYMENT_SUBMITTED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot review", "This appointment is not waiting for payment verification");
        }

        proof.setStatus(proofStatus);
        proof.setReviewedByUserId(actor.userId());
        proof.setReviewedAt(Instant.now());
        proof.setReviewNote(blankToNull(request == null ? null : request.note()));

        AppointmentStatus previous = appointment.getStatus();
        appointment.setStatus(appointmentStatus);
        appointmentRepository.save(appointment);
        PaymentProof saved = paymentProofRepository.save(proof);
        String note = proof.getReviewNote() == null ? action.replace('_', ' ').toLowerCase() : proof.getReviewNote();
        appointmentHistoryService.record(appointment, previous, appointment.getStatus(), action, note, actor.userId());
        return AppointmentMapper.toResponse(saved);
    }

    private PaymentProof requireVisible(Long id, AuthenticatedUser actor) {
        PaymentProof proof = paymentProofRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment proof not found", "No payment proof exists with id " + id));
        requireCanViewPayment(proof.getAppointment(), actor);
        return proof;
    }

    private void requireCanUpload(Appointment appointment, AuthenticatedUser actor) {
        if (actor.hasRole("RECEPTIONIST")) {
            return;
        }
        if (actor.hasRole("PATIENT") && appointment.getPatientId().equals(actor.userId())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Only the patient or a receptionist can upload payment proof");
    }

    private void requireCanViewPayment(Appointment appointment, AuthenticatedUser actor) {
        if (isStaff(actor)) {
            return;
        }
        if (actor.hasRole("PATIENT") && appointment.getPatientId().equals(actor.userId())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "You cannot access this payment proof");
    }

    private boolean isStaff(AuthenticatedUser actor) {
        return actor.hasRole("RECEPTIONIST") || actor.hasRole("ADMINISTRATOR");
    }

    private void requireStaff(AuthenticatedUser actor) {
        if (!isStaff(actor)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Only receptionists or administrators can review payments");
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public record PaymentFile(Resource resource, String contentType, String filename) {
    }
}
