package com.mindcare.clinic.service;

import com.mindcare.clinic.domain.Specialization;
import com.mindcare.clinic.dto.SpecializationRequest;
import com.mindcare.clinic.dto.SpecializationResponse;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.mapper.ClinicMapper;
import com.mindcare.clinic.repository.SpecializationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SpecializationService {

    private final SpecializationRepository specializationRepository;

    public SpecializationService(SpecializationRepository specializationRepository) {
        this.specializationRepository = specializationRepository;
    }

    @Transactional(readOnly = true)
    public List<SpecializationResponse> list() {
        return specializationRepository.findAll().stream().map(ClinicMapper::toResponse).toList();
    }

    @Transactional
    public SpecializationResponse create(SpecializationRequest request) {
        String name = request.name().trim();
        if (specializationRepository.existsByNameIgnoreCase(name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Specialization exists", "A specialization with this name already exists");
        }
        Specialization specialization = new Specialization();
        specialization.setName(name);
        specialization.setDescription(blankToNull(request.description()));
        return ClinicMapper.toResponse(specializationRepository.save(specialization));
    }

    @Transactional
    public SpecializationResponse update(Long id, SpecializationRequest request) {
        Specialization specialization = require(id);
        String name = request.name().trim();
        specializationRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Specialization exists", "A specialization with this name already exists");
                });
        specialization.setName(name);
        specialization.setDescription(blankToNull(request.description()));
        return ClinicMapper.toResponse(specializationRepository.save(specialization));
    }

    @Transactional(readOnly = true)
    public Set<Specialization> requireAll(Set<Long> ids) {
        List<Specialization> found = specializationRepository.findAllById(ids);
        if (found.size() != ids.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid specialization", "One or more specializations do not exist");
        }
        return new HashSet<>(found);
    }

    private Specialization require(Long id) {
        return specializationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Specialization not found", "No specialization exists with id " + id));
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
