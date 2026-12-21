# MindCare – Psychiatric Clinic Appointment Management System

## 1. System Overview

MindCare is a web-based Psychiatric Clinic Appointment Management System designed to make appointment booking and management easier for patients, receptionists, psychiatrists, and clinic administrators.

The system provides a website where patients can learn about the clinic, view information about its psychiatrists, check their availability, see the consultation fee, and book appointments online. Patients can also upload payment screenshots as proof of payment and track the status of their appointments.

The system provides a dedicated portal for receptionists to manage patient appointments, verify payments, confirm bookings, and handle walk-in patients. Psychiatrists can manage their availability and view their appointment schedules, while administrators can manage user accounts, monitor clinic activities through a statistical dashboard, and use an AI assistant to obtain information about the clinic's operations.

Each consultation session is scheduled for one hour.

## 2. System Users and Their Responsibilities

### 2.1 Patient

Patients can access the clinic's website to view information about the clinic and its services. They can:

- View general information about the clinic.
- View psychiatrist profiles, specializations, and other relevant information.
- Check the available dates and times of each psychiatrist.
- View the consultation fee for a one-hour session.
- Register and log in to their accounts.
- Book an appointment by selecting a psychiatrist and an available time slot.
- Upload a screenshot or receipt as proof of payment.
- View their appointment records and payment verification status.
- Receive notifications when an appointment is confirmed, rescheduled, or cancelled.
- Select another available appointment time when their existing appointment requires rescheduling.

### 2.2 Receptionist

The receptionist is responsible for handling appointment bookings and coordinating patient appointments with psychiatrists.

The receptionist can:

- View all patient appointment records.
- View appointments according to psychiatrist, date, and time.
- Review uploaded payment screenshots.
- Verify patient payments and approve or reject appointment requests.
- Confirm appointments after successful payment verification.
- Register walk-in patients who visit the clinic physically.
- Book appointments for walk-in patients by checking available psychiatrists and time slots.
- Reschedule or cancel appointments when necessary.
- View appointments affected by changes in psychiatrist availability.
- Receive notifications about psychiatrist schedule changes and appointments requiring rescheduling.

### 2.3 Psychiatrist

Psychiatrists use the system to manage their availability and monitor their appointment schedules.

They can:

- View their assigned patient appointments.
- View their daily and upcoming appointment schedules.
- See appointment details, including patient information, date, and time.
- View newly confirmed, rescheduled, and cancelled appointments.
- Update their availability by adding or removing available dates and time slots.
- Receive notifications about changes to their appointment schedules.

When a psychiatrist changes their availability and an existing appointment is affected, the system identifies the affected appointment and marks it as requiring rescheduling. The patient and receptionist are notified so that another suitable appointment time can be arranged.

### 2.4 Administrator

The administrator is responsible for managing the system and monitoring the overall activities of the clinic.

The administrator can:

- Access a dashboard containing statistical information about clinic activities.
- View the total number of appointments within a selected period.
- Monitor confirmed, pending, cancelled, completed, and rescheduled appointments.
- View appointment statistics for individual psychiatrists.
- Monitor psychiatrist availability and reported unavailability.
- Manage user accounts.
- Create accounts for receptionists and psychiatrists.
- Assign roles and manage user access permissions.
- Activate and deactivate user accounts.
- Manage clinic information and consultation fees.
- Access the AI assistant to ask questions about clinic operations and obtain information from the system.

## 3. AI Assistant

The system includes an AI assistant designed to help the administrator understand clinic activities and obtain operational information through natural-language questions.

The administrator can ask questions such as:

- How many appointments were booked this month?
- How many appointments were cancelled this month?
- Which psychiatrist has the highest number of appointments?
- How many appointments are waiting for payment verification?
- How many appointments were rescheduled this month?
- Which psychiatrists were unavailable during a selected period?

The AI assistant retrieves actual information from the system's data and provides understandable responses. It is intended for administrative and statistical purposes, not for diagnosing patients or recommending medical treatment.

## 4. Appointment and Payment Management

Patients can book available appointment slots through the website. Each appointment represents a one-hour consultation with a selected psychiatrist.

After booking, the patient uploads a screenshot or receipt as proof of payment. The appointment remains pending until the receptionist reviews and verifies the payment.

Once the payment is successfully verified, the receptionist confirms the appointment, and the patient receives a notification.

If a psychiatrist becomes unavailable after an appointment has been confirmed, the system identifies the affected appointment and marks it as requiring rescheduling. The patient and receptionist receive notifications, and another available appointment time can be selected.

The system also allows receptionists to handle walk-in patients and create appointments for them using the same availability and booking rules.

## 5. Overall Purpose

MindCare aims to reduce the manual work involved in managing psychiatric clinic appointments, improve communication between patients and clinic staff, prevent scheduling conflicts, and provide better visibility into clinic activities.

By bringing patient booking, payment verification, psychiatrist availability, appointment management, notifications, and administrative reporting into one platform, the system provides a more organized and accessible way for the clinic to manage its daily operations.
