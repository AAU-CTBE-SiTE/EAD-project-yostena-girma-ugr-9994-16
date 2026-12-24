package com.mindcare.clinic.service;

import com.mindcare.clinic.config.AppointmentProperties;
import com.mindcare.clinic.domain.ConsultationFee;
import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.dto.ConsultationFeeRequest;
import com.mindcare.clinic.dto.ConsultationFeeResponse;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.mapper.ClinicMapper;
import com.mindcare.clinic.repository.ConsultationFeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ConsultationFeeService {

    private final ConsultationFeeRepository consultationFeeRepository;
    private final PsychiatristService psychiatristService;
    private final AppointmentProperties appointmentProperties;

    public ConsultationFeeService(
            ConsultationFeeRepository consultationFeeRepository,
            PsychiatristService psychiatristService,
            AppointmentProperties appointmentProperties
    ) {
        this.consultationFeeRepository = consultationFeeRepository;
        this.psychiatristService = psychiatristService;
        this.appointmentProperties = appointmentProperties;
    }

    @Transactional(readOnly = true)
    public List<ConsultationFeeResponse> listActive() {
        return consultationFeeRepository.findByActiveTrueOrderByEffectiveFromDesc().stream()
                .map(ClinicMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConsultationFeeResponse getApplicableFee(Long psychiatristId) {
        if (psychiatristId != null) {
            psychiatristService.require(psychiatristId);
            return consultationFeeRepository.findFirstByPsychiatristIdAndActiveTrueOrderByEffectiveFromDesc(psychiatristId)
                    .or(consultationFeeRepository::findFirstByPsychiatristIsNullAndActiveTrueOrderByEffectiveFromDesc)
                    .map(ClinicMapper::toResponse)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee not found", "No consultation fee is configured"));
        }
        return consultationFeeRepository.findFirstByPsychiatristIsNullAndActiveTrueOrderByEffectiveFromDesc()
                .map(ClinicMapper::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Fee not found", "No consultation fee is configured"));
    }

    @Transactional
    public ConsultationFeeResponse create(ConsultationFeeRequest request) {
        ConsultationFee fee = new ConsultationFee();
        if (request.psychiatristId() != null) {
            Psychiatrist psychiatrist = psychiatristService.require(request.psychiatristId());
            fee.setPsychiatrist(psychiatrist);
        }
        fee.setAmount(request.amount());
        fee.setCurrency(request.currency() == null || request.currency().isBlank() ? "ETB" : request.currency().trim().toUpperCase());
        fee.setDurationMinutes(appointmentProperties.getDurationMinutes());
        fee.setActive(true);
        fee.setEffectiveFrom(request.effectiveFrom() == null ? LocalDate.now() : request.effectiveFrom());
        return ClinicMapper.toResponse(consultationFeeRepository.save(fee));
    }
}
