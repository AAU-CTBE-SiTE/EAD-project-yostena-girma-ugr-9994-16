package com.mindcare.appointment.repository;

import com.mindcare.appointment.domain.PaymentProof;
import com.mindcare.appointment.domain.PaymentProofStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentProofRepository extends JpaRepository<PaymentProof, Long> {

    List<PaymentProof> findByAppointmentIdOrderByUploadedAtDesc(Long appointmentId);

    Optional<PaymentProof> findFirstByAppointmentIdOrderByUploadedAtDesc(Long appointmentId);

    Page<PaymentProof> findByStatus(PaymentProofStatus status, Pageable pageable);
}
