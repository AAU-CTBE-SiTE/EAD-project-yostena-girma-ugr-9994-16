package com.mindcare.appointment.service;

import com.mindcare.appointment.config.PaymentProperties;
import com.mindcare.appointment.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class PaymentProofStorage {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "application/pdf");
    private static final long MAX_BYTES = 5 * 1024 * 1024;

    private final PaymentProperties paymentProperties;

    public PaymentProofStorage(PaymentProperties paymentProperties) {
        this.paymentProperties = paymentProperties;
    }

    public StoredPaymentFile store(Long appointmentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing file", "A payment proof file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File too large", "Payment proof must be 5 MB or smaller");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file type", "Payment proof must be a JPEG, PNG, or PDF file");
        }
        String original = sanitize(file.getOriginalFilename());
        String stored = UUID.randomUUID() + extension(original, contentType);
        Path directory = Path.of(paymentProperties.getUploadDir(), String.valueOf(appointmentId)).toAbsolutePath().normalize();
        Path target = directory.resolve(stored).normalize();
        if (!target.startsWith(directory)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file", "The payment proof file name is not allowed");
        }
        try {
            Files.createDirectories(directory);
            file.transferTo(target);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Upload failed", "The payment proof could not be stored");
        }
        return new StoredPaymentFile(original, stored, contentType, file.getSize(), target);
    }

    public Path resolve(Long appointmentId, String storedFilename) {
        Path directory = Path.of(paymentProperties.getUploadDir(), String.valueOf(appointmentId)).toAbsolutePath().normalize();
        Path target = directory.resolve(storedFilename).normalize();
        if (!target.startsWith(directory) || !Files.exists(target)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found", "The payment proof file is not available");
        }
        return target;
    }

    private String sanitize(String filename) {
        if (filename == null || filename.isBlank()) {
            return "payment-proof";
        }
        return Path.of(filename).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extension(String original, String contentType) {
        int index = original.lastIndexOf('.');
        if (index >= 0) {
            return original.substring(index).toLowerCase(Locale.ROOT);
        }
        return switch (contentType) {
            case "image/png" -> ".png";
            case "application/pdf" -> ".pdf";
            default -> ".jpg";
        };
    }

    public record StoredPaymentFile(
            String originalFilename,
            String storedFilename,
            String contentType,
            long fileSize,
            Path path
    ) {
    }
}
