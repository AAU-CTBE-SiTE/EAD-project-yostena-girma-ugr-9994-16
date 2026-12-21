# MindCare – Technical Development Plan

## 1. Purpose of This Document

This document explains how MindCare should be designed and developed to meet the requirements of the EAD final capstone project.

MindCare is a web-based Psychiatric Clinic Appointment Management System. It will use a React frontend and a Spring Boot microservices backend.

The system has four user roles:

- Patient
- Receptionist
- Psychiatrist
- Administrator

Each consultation appointment is one hour long.

The implementation must satisfy the teacher's required architecture, security, AI integration, testing, monitoring, Docker, CI/CD, and documentation requirements.

---

## 2. Technology Stack

| Area | Technology |
|---|---|
| Frontend | React + Vite + TypeScript |
| Backend | Java + Spring Boot |
| Build tool | Maven |
| Database | MySQL |
| Data access | Spring Data JPA + Hibernate |
| API communication | REST and Spring Cloud OpenFeign or RestClient |
| API Gateway | Spring Cloud Gateway |
| Service discovery | Netflix Eureka |
| Central configuration | Spring Cloud Config Server |
| Authentication | Spring Security + JWT |
| Password hashing | BCrypt |
| AI integration | Spring AI + Ollama |
| API documentation | Springdoc OpenAPI |
| Monitoring | Spring Boot Actuator |
| Distributed tracing | OpenTelemetry + Jaeger |
| Testing | JUnit 5 + Mockito |
| Containers | Docker + Docker Compose |
| CI/CD | GitHub Actions |

Use compatible versions of Java, Spring Boot, and Spring Cloud. The Spring Cloud release train must be compatible with the selected Spring Boot version.

---

## 3. System Architecture

MindCare will be developed as a microservices application.

The frontend communicates with the backend through the API Gateway. The Gateway routes requests to the appropriate service.

### 3.1 Business Microservices

The project will contain at least four independent business services.

#### A. User Service

**Responsibility:** User accounts, authentication, and authorization.

Main functions:

- Patient registration.
- Login and logout.
- Create and manage receptionist accounts.
- Create and manage psychiatrist accounts.
- Manage administrator accounts.
- Store user roles and account status.
- Authenticate users and issue JWT tokens.
- Apply role-based access rules.

Suggested database tables:

- `users`
- `roles`
- `user_roles`

#### B. Clinic Service

**Responsibility:** Clinic information and psychiatrist information.

Main functions:

- Manage clinic information.
- Manage psychiatrist profiles and specializations.
- Manage consultation fees.
- Manage psychiatrist availability.
- Provide available dates and time slots to the Appointment Service.
- Update availability when a psychiatrist changes their schedule.

Suggested database tables:

- `psychiatrists`
- `specializations`
- `availability`
- `consultation_fees`
- `clinic_information`

A psychiatrist profile should reference the corresponding User Service account using its user ID. This is a service-level reference, not a foreign key across service databases.

#### C. Appointment Service

**Responsibility:** Appointment booking, payment verification, and appointment status management.

Main functions:

- Create online patient appointments.
- Create walk-in appointments for receptionists.
- Check psychiatrist availability through the Clinic Service.
- Prevent double booking.
- Apply the one-hour appointment duration.
- Accept payment proof uploads.
- Allow receptionists to verify or reject payment proof.
- Confirm appointments after successful payment verification.
- Cancel and reschedule appointments.
- Record appointment status changes.
- Identify appointments affected by psychiatrist availability changes.
- Provide appointment information and statistics to other services.

Suggested database tables:

- `appointments`
- `payment_proofs`
- `appointment_history`

The Appointment Service stores patient and psychiatrist IDs as references to records owned by the User Service and Clinic Service. It does not directly access their databases.

#### D. AI Service

**Responsibility:** AI-powered administrative and statistical assistance.

Main functions:

- Provide an AI assistant for administrators.
- Use Spring AI and Ollama.
- Interpret natural-language questions.
- Use tool/function calling to request real information from the Appointment Service and Clinic Service.
- Return answers based on the data returned by those services.

Example questions:

- How many appointments were booked this month?
- How many appointments are waiting for payment verification?
- How many appointments were cancelled?
- Which psychiatrist has the most appointments?
- Which psychiatrists were unavailable during a selected period?

The AI assistant must use actual application data. It must not invent statistics, diagnose patients, or recommend medical treatment.

The AI Service does not need to maintain a separate copy of appointment or psychiatrist records.

### 3.2 Supporting Infrastructure Applications

These are separate applications or infrastructure components that support the business services.

| Component | Responsibility |
|---|---|
| API Gateway | Provides a single entry point and routes requests to services. |
| Eureka Server | Allows services to register and discover one another. |
| Config Server | Provides centralized configuration from a separate GitHub configuration repository. |
| Jaeger | Displays distributed traces across services. |
| Ollama | Runs the language model used by Spring AI. |

### 3.3 High-Level Architecture

```text
                         React + Vite Frontend
                                  |
                                  v
                         Spring Cloud Gateway
                                  |
          +-----------------------+-----------------------+
          |                       |                       |
          v                       v                       v
     User Service           Clinic Service         Appointment Service
          |                       |                       |
          v                       v                       v
       User DB                 Clinic DB              Appointment DB
                                                          |
                                                          |
                                                    AI Service
                                                          |
                                                          v
                                                     Spring AI
                                                          |
                                                          v
                                                        Ollama

Supporting infrastructure:
- Eureka Server
- Config Server
- Jaeger
```

The AI Service communicates with the relevant business services through their APIs. Services must not directly access another service's database.

---

## 4. Frontend Structure

The frontend will be one React application. The pages and features displayed to a user depend on their authenticated role.

### 4.1 Public Website and Patient Portal

Pages and functions:

- Clinic homepage and information.
- Psychiatrist directory and profiles.
- Psychiatrist availability.
- Consultation fees.
- Patient registration and login.
- Appointment booking.
- Payment proof upload.
- Patient appointment history and status.
- Notifications.

### 4.2 Receptionist Portal

Pages and functions:

- Receptionist dashboard.
- View and filter appointment records.
- Review payment proof.
- Verify or reject payment proof.
- Confirm appointments.
- Register walk-in patients.
- Book appointments for walk-in patients.
- Reschedule and cancel appointments.
- View appointments affected by psychiatrist schedule changes.

### 4.3 Psychiatrist Portal

Pages and functions:

- Psychiatrist dashboard.
- View assigned appointments.
- View daily and upcoming schedules.
- Add or update availability.
- View cancelled and rescheduled appointments.
- Receive schedule notifications.

### 4.4 Administrator Portal

Pages and functions:

- Statistical dashboard.
- Appointment statistics and filters.
- Psychiatrist activity and availability information.
- User account management.
- Role assignment and account activation/deactivation.
- Clinic information and consultation fee management.
- AI assistant.

The frontend must include loading, empty, and error states. Protected routes and role-aware navigation must prevent users from accessing pages that do not belong to their roles. Backend authorization must also enforce permissions; hiding a page in React is not sufficient security.

---

## 5. Main Business Workflows

### 5.1 Online Appointment Booking

1. The patient logs in.
2. The patient views psychiatrist profiles and available time slots.
3. The patient selects a psychiatrist and an available one-hour slot.
4. The patient submits the booking request.
5. The Appointment Service checks availability with the Clinic Service.
6. The Appointment Service checks for booking conflicts.
7. The appointment is created with a pending payment-verification status.
8. The patient uploads payment proof.
9. The receptionist reviews the payment proof.
10. The receptionist verifies or rejects the proof.
11. If verified, the receptionist confirms the appointment.
12. The patient receives a notification about the result.

### 5.2 Walk-In Appointment Booking

1. The patient visits the clinic.
2. The receptionist registers or finds the patient's account.
3. The receptionist checks psychiatrist availability.
4. The receptionist selects an available one-hour slot.
5. The receptionist creates the appointment.
6. The receptionist records the payment verification result according to the clinic's process.
7. The patient receives the appointment details.

### 5.3 Psychiatrist Availability Change

1. The psychiatrist updates their availability.
2. The Clinic Service saves the change.
3. The system identifies existing appointments affected by the change.
4. The Appointment Service marks those appointments as requiring rescheduling.
5. The patient and receptionist are notified.
6. The patient or receptionist arranges another available time.
7. The updated appointment information is visible to the patient, receptionist, and psychiatrist.

An appointment affected by a schedule change should not be permanently cancelled automatically. It should be marked for rescheduling until a new time is arranged or the appointment is explicitly cancelled.

### 5.4 AI Assistant

1. The administrator opens the AI assistant.
2. The administrator asks an operational question.
3. The AI Service interprets the question.
4. Spring AI selects an approved tool/function.
5. The tool requests the required information from the relevant business service.
6. The business service returns actual data.
7. The AI Service produces a response based on the returned data.

---

## 6. Security Requirements

Security must be implemented in the backend using Spring Security and JWT.

Required features:

- Stateless authentication using JWT.
- Password hashing using BCrypt.
- Role-based access control for Patient, Receptionist, Psychiatrist, and Administrator.
- Authorization checks on protected API endpoints.
- Validation of authenticated user identity when accessing patient or psychiatrist records.
- Secure handling of payment proof files.
- Secrets and credentials must not be committed to GitHub.

Example permission principles:

| Role | Main permissions |
|---|---|
| Patient | Manage their own profile and appointments; upload their payment proof. |
| Receptionist | Manage patient bookings, walk-in bookings, and payment verification. |
| Psychiatrist | View their own appointments and manage their own availability. |
| Administrator | Manage accounts, roles, clinic settings, reports, and the AI assistant. |

The backend must verify permissions even if the frontend already hides unauthorized controls.

---

## 7. API Design and Service Communication

- Use REST APIs for communication between the frontend and backend.
- Route frontend requests through Spring Cloud Gateway.
- Use OpenFeign or RestClient for communication between backend services.
- Configure connection and read timeouts.
- Provide appropriate fallback or error behavior when a downstream service is unavailable.
- Use DTOs for request and response data.
- Do not expose JPA entities directly from controllers.
- Use `@Valid` for request validation.
- Implement centralized exception handling using `@RestControllerAdvice`.
- Return consistent error responses, preferably using ProblemDetail.
- Add pagination and filtering to list endpoints where appropriate.
- Use `@Transactional` for operations that require transaction boundaries within a service.

Each service must have Springdoc OpenAPI documentation. The API documentation should also be accessible through an aggregated Swagger UI at the Gateway.

A Postman collection must be prepared for testing the APIs.

---

## 8. Database and Data Ownership

Each data-owning business service must own its database.

| Service | Database |
|---|---|
| User Service | User database |
| Clinic Service | Clinic database |
| Appointment Service | Appointment database |
| AI Service | No separate business database required initially |

Important rules:

- A service accesses its own database.
- A service requests another service's data through an API.
- Do not create cross-service database foreign keys.
- Store external record IDs when a service needs to refer to records owned by another service.
- Prevent double booking when creating or rescheduling appointments.
- Record important appointment status changes in appointment history.

---

## 9. Testing Requirements

Use JUnit 5 and Mockito.

The project should include:

### Unit tests

Test service-layer business logic, including:

- User registration and authentication logic.
- Role and permission rules.
- Availability management.
- Appointment booking and conflict prevention.
- Payment verification.
- Appointment rescheduling.
- AI tool/function behavior where practical.

### Integration tests

Create two or three integration tests covering important application workflows. Testcontainers is encouraged for tests that need real databases or infrastructure.

Possible integration scenarios:

- Booking an appointment and preventing a duplicate booking.
- Verifying payment and confirming an appointment.
- Changing psychiatrist availability and identifying affected appointments.

Tests must run in the CI pipeline.

---

## 10. Monitoring and Distributed Tracing

The project must use:

- Spring Boot Actuator for health and metrics endpoints.
- OpenTelemetry for collecting distributed traces.
- Jaeger for viewing traces.

A request should be traceable across the frontend entry point, API Gateway, business services, downstream service calls, and database operations where supported.

Trace IDs should be included in application logs so that a request can be followed during debugging.

The final demonstration should show an end-to-end trace in Jaeger.

---

## 11. Docker and Docker Compose

Create a multi-stage Dockerfile for every Spring Boot service and the React frontend.

Use Docker Compose to run the complete application and its infrastructure.

The Compose setup should include:

- React frontend.
- API Gateway.
- User Service.
- Clinic Service.
- Appointment Service.
- AI Service.
- Eureka Server.
- Config Server.
- Separate databases for data-owning services.
- Jaeger.
- Ollama.

Docker Compose should include:

- Health checks.
- Persistent volumes for database data and other required persistent files.
- Appropriate service dependencies.
- Environment-based configuration.

The application should support both `dev` and `docker` Spring profiles.

---

## 12. Centralized Configuration and Secrets

The Config Server must read configuration from a separate GitHub configuration repository.

Requirements:

- Create a separate configuration repository.
- Store per-service configuration files.
- Support `dev` and `docker` profiles.
- Configure services to retrieve their configuration from Config Server.
- Demonstrate changing a configuration value in the GitHub configuration repository and showing the effect in the running application.

Secrets must not be stored in Git.

Use environment variables for sensitive values such as:

- Database passwords.
- JWT secrets.
- AI provider credentials, if applicable.
- Other private configuration values.

Commit an `.env.example` file containing example variable names and non-secret placeholders. Add the real `.env` file to `.gitignore`.

---

## 13. CI/CD with GitHub Actions

Create a workflow at:

```text
.github/workflows/ci.yml
```

The workflow should run on pushes to the main branch and pull requests.

It should:

1. Set up the required Java and Node.js versions.
2. Cache Maven dependencies.
3. Build the backend services.
4. Run backend tests.
5. Build the frontend.
6. Package the services.
7. Upload test reports and other required build artifacts.
8. Build Docker images.

Docker images should only be published or built for the main branch according to the project's CI configuration and submission requirements.

The final main branch should have a successful green CI run.

---

## 14. Suggested Repository Structure

```text
MindCare/
│
├── backend/
│   ├── user-service/
│   ├── clinic-service/
│   ├── appointment-service/
│   ├── ai-service/
│   ├── api-gateway/
│   ├── discovery-server/
│   └── config-server/
│
├── frontend/
│
├── docker/
│
├── postman/
│
├── .github/
│   └── workflows/
│       └── ci.yml
│
├── docker-compose.yml
├── .env.example
├── .gitignore
├── README.md
└── DEPLOYMENT.md
```

The Config Server configuration files must be stored in a separate GitHub repository, not inside the main application repository.

---

## 15. Recommended Development Order

Develop the system incrementally. Build and test each part before moving to the next.

### Phase 1: Planning and design

- Finalize the system requirements.
- Define business rules.
- Design the service responsibilities.
- Design database tables and relationships.
- Define API endpoints.
- Create the main and configuration GitHub repositories.

### Phase 2: Infrastructure

- Create Eureka Server.
- Create Config Server.
- Create API Gateway.
- Configure service registration and discovery.
- Connect Config Server to the separate GitHub configuration repository.

### Phase 3: Core backend

- Develop User Service.
- Develop Clinic Service.
- Develop Appointment Service.
- Configure separate databases.
- Implement DTOs, validation, and exception handling.
- Implement communication between services.

### Phase 4: Security

- Implement JWT authentication.
- Configure Spring Security.
- Configure BCrypt.
- Implement role-based access control.
- Test permissions for all four roles.

### Phase 5: AI

- Develop AI Service.
- Configure Spring AI and Ollama.
- Implement tool/function calling.
- Connect the AI assistant to real application data.
- Test administrative questions.

### Phase 6: Frontend

- Develop the public clinic website.
- Develop the patient portal.
- Develop the receptionist portal.
- Develop the psychiatrist portal.
- Develop the administrator portal.
- Connect frontend pages to backend APIs.
- Implement loading, empty, and error states.

### Phase 7: Testing and monitoring

- Write unit tests.
- Write integration tests.
- Add OpenAPI documentation.
- Configure Actuator.
- Configure OpenTelemetry and Jaeger.
- Verify end-to-end tracing.

### Phase 8: Docker and CI/CD

- Create Dockerfiles.
- Configure Docker Compose.
- Add health checks and persistent volumes.
- Configure environment variables.
- Configure GitHub Actions.
- Verify that the CI workflow succeeds.

### Phase 9: Documentation and final demonstration

- Complete README.md.
- Complete DEPLOYMENT.md.
- Prepare the Postman collection.
- Document architecture and setup instructions.
- Capture a Jaeger trace screenshot.
- Demonstrate a configuration change from the GitHub configuration repository.
- Demonstrate the AI assistant using real application data.
- Prepare to explain the architecture and make a small code change during the technical defense.

---

## 16. Final Submission Checklist

Before submission, verify that the project includes:

- [ ] Main GitHub repository under the required organization and naming format.
- [ ] Separate GitHub configuration repository.
- [ ] At least three independent business microservices.
- [ ] Spring Cloud Gateway.
- [ ] Eureka service discovery.
- [ ] Config Server connected to the separate GitHub repository.
- [ ] OpenFeign or RestClient communication with timeouts and fallback/error handling.
- [ ] Separate databases for data-owning services.
- [ ] Spring Data JPA and Hibernate.
- [ ] DTOs and request validation.
- [ ] Centralized exception handling.
- [ ] JWT authentication and role-based access control.
- [ ] Spring AI feature using actual application data.
- [ ] OpenAPI documentation for every service.
- [ ] Aggregated Swagger UI at the Gateway.
- [ ] Postman collection.
- [ ] JUnit 5 and Mockito tests.
- [ ] Two or three integration tests.
- [ ] Actuator health and metrics.
- [ ] OpenTelemetry and Jaeger tracing.
- [ ] Dockerfile for every service and the frontend.
- [ ] Docker Compose with required services and infrastructure.
- [ ] `dev` and `docker` profiles.
- [ ] `.env.example` and a correct `.gitignore`.
- [ ] GitHub Actions CI workflow.
- [ ] README.md.
- [ ] DEPLOYMENT.md.
- [ ] Required screenshots and demonstration evidence.

---

## 17. Important Implementation Principles

1. Build the system incrementally and understand the code you write.
2. Keep each microservice responsible for its own business area and database.
3. Do not divide services according to user roles.
4. Do not expose JPA entities directly through REST controllers.
5. Do not allow one service to access another service's database directly.
6. Enforce authorization in the backend, not only in the frontend.
7. Make the AI assistant retrieve real data instead of generating unsupported answers.
8. Keep secrets out of the GitHub repositories.
9. Test each service and important workflow before integrating everything.
10. Keep a clear Git history showing the development progress.

**The goal is not only to make MindCare work. The goal is to build it in a way that demonstrates the architecture and engineering practices required by the capstone specification.**
