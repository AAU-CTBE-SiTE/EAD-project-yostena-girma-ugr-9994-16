package com.mindcare.clinic.service;

import com.mindcare.clinic.config.AppointmentProperties;
import com.mindcare.clinic.domain.Availability;
import com.mindcare.clinic.domain.Psychiatrist;
import com.mindcare.clinic.dto.AvailabilityRequest;
import com.mindcare.clinic.dto.AvailabilityResponse;
import com.mindcare.clinic.dto.TimeSlotResponse;
import com.mindcare.clinic.exception.ApiException;
import com.mindcare.clinic.mapper.ClinicMapper;
import com.mindcare.clinic.repository.AvailabilityRepository;
import com.mindcare.clinic.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepository;
    private final PsychiatristService psychiatristService;
    private final AppointmentProperties appointmentProperties;

    public AvailabilityService(
            AvailabilityRepository availabilityRepository,
            PsychiatristService psychiatristService,
            AppointmentProperties appointmentProperties
    ) {
        this.availabilityRepository = availabilityRepository;
        this.psychiatristService = psychiatristService;
        this.appointmentProperties = appointmentProperties;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> list(Long psychiatristId, LocalDate from, LocalDate to) {
        psychiatristService.require(psychiatristId);
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end = to == null ? start.plusDays(30) : to;
        if (end.isBefore(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid date range", "The end date must be on or after the start date");
        }
        return availabilityRepository
                .findByPsychiatristIdAndAvailableDateBetweenOrderByAvailableDateAscStartTimeAsc(psychiatristId, start, end)
                .stream()
                .map(ClinicMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimeSlotResponse> listSlots(Long psychiatristId, LocalDate date) {
        Psychiatrist psychiatrist = psychiatristService.require(psychiatristId);
        if (!psychiatrist.isActive()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Psychiatrist not found", "This psychiatrist is not currently available for booking");
        }
        LocalDate slotDate = date == null ? LocalDate.now() : date;
        int duration = appointmentProperties.getDurationMinutes();
        List<TimeSlotResponse> slots = new ArrayList<>();
        for (Availability availability : availabilityRepository.findByPsychiatristIdAndAvailableDateOrderByStartTimeAsc(psychiatristId, slotDate)) {
            LocalTime cursor = availability.getStartTime();
            while (!cursor.plusMinutes(duration).isAfter(availability.getEndTime())) {
                slots.add(new TimeSlotResponse(
                        psychiatristId,
                        slotDate,
                        cursor,
                        cursor.plusMinutes(duration),
                        duration
                ));
                cursor = cursor.plusMinutes(duration);
            }
        }
        return slots;
    }

    @Transactional
    public AvailabilityResponse create(AvailabilityRequest request, AuthenticatedUser actor) {
        Psychiatrist psychiatrist = resolvePsychiatrist(request.psychiatristId(), actor);
        if (!psychiatrist.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Inactive psychiatrist", "Availability cannot be added for an inactive psychiatrist");
        }
        validateWindow(request.startTime(), request.endTime());
        ensureNoOverlap(psychiatrist.getId(), request.availableDate(), request.startTime(), request.endTime(), null);

        Availability availability = new Availability();
        availability.setPsychiatrist(psychiatrist);
        availability.setAvailableDate(request.availableDate());
        availability.setStartTime(request.startTime());
        availability.setEndTime(request.endTime());
        return ClinicMapper.toResponse(availabilityRepository.save(availability));
    }

    @Transactional
    public void delete(Long id, AuthenticatedUser actor) {
        Availability availability = availabilityRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Availability not found", "No availability exists with id " + id));
        assertCanManage(availability.getPsychiatrist(), actor);
        availabilityRepository.delete(availability);
    }

    private Psychiatrist resolvePsychiatrist(Long psychiatristId, AuthenticatedUser actor) {
        if (actor.hasRole("ADMINISTRATOR")) {
            if (psychiatristId == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Psychiatrist required", "psychiatristId is required when an administrator adds availability");
            }
            return psychiatristService.require(psychiatristId);
        }
        Psychiatrist ownProfile = psychiatristService.requireByUserId(actor.userId());
        if (psychiatristId != null && !psychiatristId.equals(ownProfile.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Psychiatrists can manage only their own availability");
        }
        return ownProfile;
    }

    private void assertCanManage(Psychiatrist psychiatrist, AuthenticatedUser actor) {
        if (actor.hasRole("ADMINISTRATOR")) {
            return;
        }
        if (!psychiatrist.getUserId().equals(actor.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Psychiatrists can manage only their own availability");
        }
    }

    private void validateWindow(LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid time range", "End time must be after start time");
        }
        long minutes = Duration.between(startTime, endTime).toMinutes();
        int duration = appointmentProperties.getDurationMinutes();
        if (minutes < duration || minutes % duration != 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid time range",
                    "Availability must cover one or more complete " + duration + "-minute consultation slots"
            );
        }
    }

    private void ensureNoOverlap(Long psychiatristId, LocalDate date, LocalTime startTime, LocalTime endTime, Long ignoreId) {
        boolean overlap = availabilityRepository.findByPsychiatristIdAndAvailableDateOrderByStartTimeAsc(psychiatristId, date)
                .stream()
                .filter(existing -> ignoreId == null || !existing.getId().equals(ignoreId))
                .anyMatch(existing -> startTime.isBefore(existing.getEndTime()) && endTime.isAfter(existing.getStartTime()));
        if (overlap) {
            throw new ApiException(HttpStatus.CONFLICT, "Overlapping availability", "This time range overlaps an existing availability window");
        }
    }
}
