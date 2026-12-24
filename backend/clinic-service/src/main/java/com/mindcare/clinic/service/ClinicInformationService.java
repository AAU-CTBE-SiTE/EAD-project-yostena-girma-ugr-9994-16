package com.mindcare.clinic.service;

import com.mindcare.clinic.domain.ClinicInformation;
import com.mindcare.clinic.dto.ClinicInformationRequest;
import com.mindcare.clinic.dto.ClinicInformationResponse;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.mapper.ClinicMapper;
import com.mindcare.clinic.repository.ClinicInformationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClinicInformationService {

    private final ClinicInformationRepository clinicInformationRepository;

    public ClinicInformationService(ClinicInformationRepository clinicInformationRepository) {
        this.clinicInformationRepository = clinicInformationRepository;
    }

    @Transactional(readOnly = true)
    public ClinicInformationResponse getClinicInformation() {
        return ClinicMapper.toResponse(requireClinic());
    }

    @Transactional
    public ClinicInformationResponse updateClinicInformation(ClinicInformationRequest request) {
        ClinicInformation clinic = clinicInformationRepository.findById(1L).orElseGet(ClinicInformation::new);
        clinic.setId(1L);
        clinic.setName(request.name().trim());
        clinic.setDescription(request.description().trim());
        clinic.setAddress(request.address().trim());
        clinic.setCity(request.city().trim());
        clinic.setPhoneNumber(request.phoneNumber().trim());
        clinic.setEmail(request.email().trim().toLowerCase());
        clinic.setOpeningHours(request.openingHours().trim());
        return ClinicMapper.toResponse(clinicInformationRepository.save(clinic));
    }

    private ClinicInformation requireClinic() {
        return clinicInformationRepository.findById(1L)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Clinic not found", "Clinic information has not been configured"));
    }
}
