package com.mindcare.appointment.domain;

public enum AppointmentStatus {
    PENDING_PAYMENT,
    PAYMENT_SUBMITTED,
    PAYMENT_VERIFIED,
    PAYMENT_REJECTED,
    CONFIRMED,
    REQUIRES_RESCHEDULING,
    CANCELLED
}
