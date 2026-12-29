package com.mindcare.appointment.web;

import com.mindcare.appointment.domain.PaymentProofStatus;
import com.mindcare.appointment.dto.PaymentProofResponse;
import com.mindcare.appointment.dto.PaymentReviewRequest;
import com.mindcare.appointment.security.CurrentUser;
import com.mindcare.appointment.service.PaymentProofService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Payment proof upload and receptionist verification")
@SecurityRequirement(name = "bearer-jwt")
public class PaymentController {

    private final PaymentProofService paymentProofService;

    public PaymentController(PaymentProofService paymentProofService) {
        this.paymentProofService = paymentProofService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PATIENT', 'RECEPTIONIST')")
    @Operation(summary = "Upload a payment proof screenshot or receipt")
    public PaymentProofResponse upload(
            @RequestParam(name = "appointmentId") Long appointmentId,
            @RequestPart("file") MultipartFile file,
            Authentication authentication
    ) {
        return paymentProofService.upload(appointmentId, file, CurrentUser.require(authentication));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECEPTIONIST', 'ADMINISTRATOR')")
    @Operation(summary = "List payment proofs with pagination and status filter")
    public Page<PaymentProofResponse> list(
            @RequestParam(name = "status", required = false) PaymentProofStatus status,
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication
    ) {
        return paymentProofService.list(status, pageable, CurrentUser.require(authentication));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one payment proof")
    public PaymentProofResponse get(@PathVariable("id") Long id, Authentication authentication) {
        return paymentProofService.get(id, CurrentUser.require(authentication));
    }

    @GetMapping("/{id}/file")
    @Operation(summary = "Download a payment proof file")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id, Authentication authentication) {
        PaymentProofService.PaymentFile file = paymentProofService.download(id, CurrentUser.require(authentication));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.filename() + "\"")
                .body(file.resource());
    }

    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('RECEPTIONIST', 'ADMINISTRATOR')")
    @Operation(summary = "Verify a submitted payment proof")
    public PaymentProofResponse verify(
            @PathVariable("id") Long id,
            @Valid @RequestBody(required = false) PaymentReviewRequest request,
            Authentication authentication
    ) {
        return paymentProofService.verify(id, request, CurrentUser.require(authentication));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('RECEPTIONIST', 'ADMINISTRATOR')")
    @Operation(summary = "Reject a submitted payment proof")
    public PaymentProofResponse reject(
            @PathVariable("id") Long id,
            @Valid @RequestBody(required = false) PaymentReviewRequest request,
            Authentication authentication
    ) {
        return paymentProofService.reject(id, request, CurrentUser.require(authentication));
    }
}
