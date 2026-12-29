package com.mindcare.appointment.service;

import com.mindcare.appointment.domain.Appointment;
import com.mindcare.appointment.domain.AppointmentHistory;
import com.mindcare.appointment.domain.AppointmentStatus;
import com.mindcare.appointment.repository.AppointmentHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class AppointmentHistoryService {

    private final AppointmentHistoryRepository appointmentHistoryRepository;

    public AppointmentHistoryService(AppointmentHistoryRepository appointmentHistoryRepository) {
        this.appointmentHistoryRepository = appointmentHistoryRepository;
    }

    @Transactional
    public void record(
            Appointment appointment,
            AppointmentStatus fromStatus,
            AppointmentStatus toStatus,
            String action,
            String note,
            Long changedByUserId
    ) {
        record(appointment, fromStatus, toStatus, action, note, changedByUserId, null, null, null, null);
    }

    @Transactional
    public void record(
            Appointment appointment,
            AppointmentStatus fromStatus,
            AppointmentStatus toStatus,
            String action,
            String note,
            Long changedByUserId,
            LocalDate previousDate,
            LocalTime previousStartTime,
            LocalDate newDate,
            LocalTime newStartTime
    ) {
        AppointmentHistory history = new AppointmentHistory();
        history.setAppointment(appointment);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setAction(action);
        history.setNote(note);
        history.setChangedByUserId(changedByUserId);
        history.setPreviousDate(previousDate);
        history.setPreviousStartTime(previousStartTime);
        history.setNewDate(newDate);
        history.setNewStartTime(newStartTime);
        appointmentHistoryRepository.save(history);
    }
}
