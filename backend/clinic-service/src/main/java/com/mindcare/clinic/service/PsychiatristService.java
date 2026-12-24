package com.mindcare.clinic.service;

import com.mindcare.clinic.client.UserDirectoryClient;
import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.dto.PsychiatristRequest;
import com.mindcare.clinic.dto.PsychiatristResponse;
import com.mindcare.clinic.dto.UpdatePsychiatristRequest;
import com.mindcare.clinic.dto.UpdatePsychiatristStatusRequest;
import com.mindcare.clinic.dto.UserAccountView;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.mapper.ClinicMapper;
import com.mindcare.clinic.repository.PsychiatristRepository;
import com.mindcare.clinic.repository.PsychiatristSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PsychiatristService {

    private final PsychiatristRepository psychiatristRepository;
    private final SpecializationService specializationService;
    private final UserDirectoryClient userDirectoryClient;

    public PsychiatristService(
            PsychiatristRepository psychiatristRepository,
            SpecializationService specializationService,
            UserDirectoryClient userDirectoryClient
    ) {
        this.psychiatristRepository = psychiatristRepository;
        this.specializationService = specializationService;
        this.userDirectoryClient = userDirectoryClient;
    }

    @Transactional(readOnly = true)
    public Page<PsychiatristResponse> list(String name, Long specializationId, Boolean active, Pageable pageable) {
        return psychiatristRepository.findAll(PsychiatristSpecifications.withFilters(name, specializationId, active), pageable)
                .map(ClinicMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PsychiatristResponse get(Long id) {
        return ClinicMapper.toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public Psychiatrist require(Long id) {
        return psychiatristRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Psychiatrist not found", "No psychiatrist exists with id " + id));
    }

    @Transactional(readOnly = true)
    public Psychiatrist requireByUserId(Long userId) {
        return psychiatristRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Psychiatrist not found", "No psychiatrist profile exists for the authenticated account"));
    }

    @Transactional
    public PsychiatristResponse create(PsychiatristRequest request, String bearerToken) {
        if (psychiatristRepository.existsByUserId(request.userId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Profile exists", "A psychiatrist profile already exists for this user account");
        }
        if (psychiatristRepository.existsByLicenseNumberIgnoreCase(request.licenseNumber().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "License exists", "A psychiatrist with this license number already exists");
        }

        UserAccountView user = userDirectoryClient.getUser(request.userId(), bearerToken);
        if (!user.active()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Inactive account", "The linked user account is deactivated");
        }
        if (user.roles() == null || !user.roles().contains("PSYCHIATRIST")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid account", "The linked user account must have the PSYCHIATRIST role");
        }

        Psychiatrist psychiatrist = new Psychiatrist();
        psychiatrist.setUserId(request.userId());
        applyProfile(psychiatrist, request.firstName(), request.lastName(), request.licenseNumber(), request.bio(), request.phoneNumber(), request.specializationIds());
        psychiatrist.setActive(true);
        return ClinicMapper.toResponse(psychiatristRepository.save(psychiatrist));
    }

    @Transactional
    public PsychiatristResponse update(Long id, UpdatePsychiatristRequest request) {
        Psychiatrist psychiatrist = require(id);
        psychiatristRepository.findByLicenseNumberIgnoreCase(request.licenseNumber().trim())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "License exists", "A psychiatrist with this license number already exists");
                });
        applyProfile(psychiatrist, request.firstName(), request.lastName(), request.licenseNumber(), request.bio(), request.phoneNumber(), request.specializationIds());
        return ClinicMapper.toResponse(psychiatristRepository.save(psychiatrist));
    }

    @Transactional
    public PsychiatristResponse updateStatus(Long id, UpdatePsychiatristStatusRequest request) {
        Psychiatrist psychiatrist = require(id);
        psychiatrist.setActive(request.active());
        return ClinicMapper.toResponse(psychiatristRepository.save(psychiatrist));
    }

    private void applyProfile(
            Psychiatrist psychiatrist,
            String firstName,
            String lastName,
            String licenseNumber,
            String bio,
            String phoneNumber,
            java.util.Set<Long> specializationIds
    ) {
        psychiatrist.setFirstName(firstName.trim());
        psychiatrist.setLastName(lastName.trim());
        psychiatrist.setLicenseNumber(licenseNumber.trim());
        psychiatrist.setBio(blankToNull(bio));
        psychiatrist.setPhoneNumber(blankToNull(phoneNumber));
        psychiatrist.setSpecializations(specializationService.requireAll(specializationIds));
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
