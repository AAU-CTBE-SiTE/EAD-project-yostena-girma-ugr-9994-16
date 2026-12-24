package com.mindcare.clinic.mapper;

import com.mindcare.clinic.domain.Availability;
import com.mindcare.clinic.domain.ClinicInformation;
import com.mindcare.clinic.domain.ConsultationFee;
import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.domain.Specialization;
import com.mindcare.clinic.dto.AvailabilityResponse;
import com.mindcare.clinic.dto.ClinicInformationResponse;
import com.mindcare.clinic.dto.ConsultationFeeResponse;
import com.mindcare.clinic.dto.PsychiatristResponse;
import com.mindcare.clinic.dto.SpecializationResponse;

import java.util.stream.Collectors;

public final class ClinicMapper {

    private ClinicMapper() {
    }

    public static ClinicInformationResponse toResponse(ClinicInformation clinic) {
        return new ClinicInformationResponse(
                clinic.getName(),
                clinic.getDescription(),
                clinic.getAddress(),
                clinic.getCity(),
                clinic.getPhoneNumber(),
                clinic.getEmail(),
                clinic.getOpeningHours()
        );
    }

    public static SpecializationResponse toResponse(Specialization specialization) {
        return new SpecializationResponse(specialization.getId(), specialization.getName(), specialization.getDescription());
    }

    public static PsychiatristResponse toResponse(Psychiatrist psychiatrist) {
        return new PsychiatristResponse(
                psychiatrist.getId(),
                psychiatrist.getUserId(),
                psychiatrist.getFirstName(),
                psychiatrist.getLastName(),
                psychiatrist.getLicenseNumber(),
                psychiatrist.getBio(),
                psychiatrist.getPhoneNumber(),
                psychiatrist.isActive(),
                psychiatrist.getSpecializations().stream().map(ClinicMapper::toResponse).collect(Collectors.toSet())
        );
    }

    public static AvailabilityResponse toResponse(Availability availability) {
        return new AvailabilityResponse(
                availability.getId(),
                availability.getPsychiatrist().getId(),
                availability.getAvailableDate(),
                availability.getStartTime(),
                availability.getEndTime()
        );
    }

    public static ConsultationFeeResponse toResponse(ConsultationFee fee) {
        Long psychiatristId = fee.getPsychiatrist() == null ? null : fee.getPsychiatrist().getId();
        return new ConsultationFeeResponse(
                fee.getId(),
                psychiatristId,
                fee.getAmount(),
                fee.getCurrency(),
                fee.getDurationMinutes(),
                fee.isActive(),
                fee.getEffectiveFrom()
        );
    }
}
