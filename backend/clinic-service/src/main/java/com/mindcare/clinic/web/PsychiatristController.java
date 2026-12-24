package com.mindcare.clinic.web;

import com.mindcare.clinic.dto.PsychiatristRequest;
import com.mindcare.clinic.dto.PsychiatristResponse;
import com.mindcare.clinic.dto.UpdatePsychiatristRequest;
import com.mindcare.clinic.dto.UpdatePsychiatristStatusRequest;
import com.mindcare.clinic.security.AuthenticatedUser;
import com.mindcare.clinic.security.CurrentUser;
import com.mindcare.clinic.service.PsychiatristService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/psychiatrists")
@Tag(name = "Psychiatrists", description = "Psychiatrist profile management")
public class PsychiatristController {

    private final PsychiatristService psychiatristService;

    public PsychiatristController(PsychiatristService psychiatristService) {
        this.psychiatristService = psychiatristService;
    }

    @GetMapping
    @Operation(summary = "List psychiatrist profiles with pagination and filters")
    public Page<PsychiatristResponse> list(
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "specializationId", required = false) Long specializationId,
            @RequestParam(name = "active", required = false) Boolean active,
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication
    ) {
        boolean admin = authentication != null
                && authentication.getPrincipal() instanceof AuthenticatedUser user
                && user.hasRole("ADMINISTRATOR");
        Boolean visibleActive = admin ? active : Boolean.TRUE;
        return psychiatristService.list(name, specializationId, visibleActive, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a psychiatrist profile")
    public PsychiatristResponse get(@PathVariable("id") Long id) {
        return psychiatristService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Create a psychiatrist profile linked to a User Service account")
    public PsychiatristResponse create(@Valid @RequestBody PsychiatristRequest request, Authentication authentication) {
        return psychiatristService.create(request, CurrentUser.bearerToken(authentication));
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Update a psychiatrist profile")
    public PsychiatristResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdatePsychiatristRequest request
    ) {
        return psychiatristService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @SecurityRequirement(name = "bearer-jwt")
    @Operation(summary = "Activate or deactivate a psychiatrist profile")
    public PsychiatristResponse updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdatePsychiatristStatusRequest request
    ) {
        return psychiatristService.updateStatus(id, request);
    }
}
