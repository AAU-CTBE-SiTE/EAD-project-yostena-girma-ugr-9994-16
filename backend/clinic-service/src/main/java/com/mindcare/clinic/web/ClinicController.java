package com.mindcare.clinic.web;

import com.mindcare.clinic.dto.ClinicInformationRequest;
import com.mindcare.clinic.dto.ClinicInformationResponse;
import com.mindcare.clinic.dto.ConsultationFeeRequest;
import com.mindcare.clinic.dto.ConsultationFeeResponse;
import com.mindcare.clinic.dto.SpecializationRequest;
import com.mindcare.clinic.dto.SpecializationResponse;
import com.mindcare.clinic.service.ClinicInformationService;
import com.mindcare.clinic.service.ConsultationFeeService;
import com.mindcare.clinic.service.SpecializationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clinic")
@Tag(name = "Clinic", description = "Clinic information, specializations, and consultation fees")
public class ClinicController {

    private final ClinicInformationService clinicInformationService;
    private final SpecializationService specializationService;
    private final ConsultationFeeService consultationFeeService;

    public ClinicController(
            ClinicInformationService clinicInformationService,
            SpecializationService specializationService,
            ConsultationFeeService consultationFeeService
    ) {
        this.clinicInformationService = clinicInformationService;
        this.specializationService = specializationService;
        this.consultationFeeService = consultationFeeService;
    }

    @GetMapping
    @Operation(summary = "Get public clinic information")
    public ClinicInformationResponse getClinic() {
        return clinicInformationService.getClinicInformation();
    }

    @PutMapping
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Update clinic information")
    public ClinicInformationResponse updateClinic(@Valid @RequestBody ClinicInformationRequest request) {
        return clinicInformationService.updateClinicInformation(request);
    }

    @GetMapping("/specializations")
    @Operation(summary = "List psychiatrist specializations")
    public List<SpecializationResponse> listSpecializations() {
        return specializationService.list();
    }

    @PostMapping("/specializations")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Create a specialization")
    public SpecializationResponse createSpecialization(@Valid @RequestBody SpecializationRequest request) {
        return specializationService.create(request);
    }

    @PutMapping("/specializations/{id}")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Update a specialization")
    public SpecializationResponse updateSpecialization(
            @PathVariable("id") Long id,
            @Valid @RequestBody SpecializationRequest request
    ) {
        return specializationService.update(id, request);
    }

    @GetMapping("/fees")
    @Operation(summary = "List active consultation fees")
    public List<ConsultationFeeResponse> listFees() {
        return consultationFeeService.listActive();
    }

    @GetMapping("/fees/current")
    @Operation(summary = "Get the applicable one-hour consultation fee")
    public ConsultationFeeResponse currentFee(@RequestParam(name = "psychiatristId", required = false) Long psychiatristId) {
        return consultationFeeService.getApplicableFee(psychiatristId);
    }

    @PostMapping("/fees")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Create a consultation fee")
    public ConsultationFeeResponse createFee(@Valid @RequestBody ConsultationFeeRequest request) {
        return consultationFeeService.create(request);
    }
}
