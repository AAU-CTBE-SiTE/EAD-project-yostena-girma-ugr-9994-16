package com.mindcare.clinic.web;

import com.mindcare.clinic.dto.AvailabilityRequest;
import com.mindcare.clinic.dto.AvailabilityResponse;
import com.mindcare.clinic.dto.TimeSlotResponse;
import com.mindcare.clinic.security.CurrentUser;
import com.mindcare.clinic.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/availability")
@Tag(name = "Availability", description = "Psychiatrist availability and one-hour time slots")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    @Operation(summary = "List availability windows for a psychiatrist")
    public List<AvailabilityResponse> list(
            @RequestParam(name = "psychiatristId") Long psychiatristId,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return availabilityService.list(psychiatristId, from, to);
    }

    @GetMapping("/slots")
    @Operation(summary = "List available one-hour consultation slots")
    public List<TimeSlotResponse> slots(
            @RequestParam(name = "psychiatristId") Long psychiatristId,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return availabilityService.listSlots(psychiatristId, date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PSYCHIATRIST', 'ADMINISTRATOR')")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Add an availability window")
    public AvailabilityResponse create(@Valid @RequestBody AvailabilityRequest request, Authentication authentication) {
        return availabilityService.create(request, CurrentUser.require(authentication));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PSYCHIATRIST', 'ADMINISTRATOR')")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Remove an availability window")
    public void delete(@PathVariable("id") Long id, Authentication authentication) {
        availabilityService.delete(id, CurrentUser.require(authentication));
    }
}
