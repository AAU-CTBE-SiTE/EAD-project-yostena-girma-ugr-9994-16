# MindCare – Psychiatric Clinic Appointment Management System

MindCare is a web-based Psychiatric Clinic Appointment Management System for patients, receptionists, psychiatrists, and clinic administrators. Patients can learn about the clinic, view psychiatrists and availability, book one-hour consultations, upload payment proof, and track appointment status. Staff portals support payment verification, walk-in booking, availability management, administration, and an AI assistant for operational questions.

## Repositories

| Repository | Purpose |
|---|---|
| [AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16](https://github.com/AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16) | Main application (frontend, microservices, Docker, CI) |
| [AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config](https://github.com/AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config) | Spring Cloud Config Server configuration (separate Git repo) |

## Technology stack

- Frontend: React + Vite + TypeScript
- Backend: Java + Spring Boot microservices (Maven)
- Gateway / discovery / config: Spring Cloud Gateway, Eureka, Config Server
- Database: MySQL (separate DB per data-owning service)
- Security: Spring Security + JWT + BCrypt
- AI: Spring AI + Ollama
- Monitoring: Actuator, OpenTelemetry, Jaeger
- Containers / CI: Docker Compose, GitHub Actions

Pinned versions: [docs/TECHNOLOGY_VERSIONS.md](docs/TECHNOLOGY_VERSIONS.md)

## Clone both repositories

```bash
git clone https://github.com/AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16.git
git clone https://github.com/AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config.git
```

Keep them as sibling folders. Copy `.env.example` to `.env` in the main repository and fill in non-secret placeholders with your local values. Never commit `.env`.

## Project structure

```text
MindCare/
├── backend/
│   ├── pom.xml
│   ├── user-service/
│   ├── clinic-service/
│   ├── appointment-service/
│   ├── ai-service/
│   ├── api-gateway/
│   ├── discovery-server/
│   └── config-server/
├── frontend/
├── docker/
├── postman/
├── docs/
├── .github/workflows/
├── .env.example
├── .gitignore
├── README.md
└── DEPLOYMENT.md
```

## Run infrastructure, User Service, Clinic Service, and Appointment Service

Requirements: Java 21, Maven 3.9.x, MySQL databases for User Service, Clinic Service, and Appointment Service, network access to the GitHub config repository.

Copy `.env.example` to `.env` and set at least `JWT_SECRET` (32+ characters), `USER_DB_*`, `CLINIC_DB_*`, `APPOINTMENT_DB_*`, and the login passwords `ADMIN_PASSWORD`, `PATIENT_PASSWORD`, `RECEPTIONIST_PASSWORD`, and `PSYCHIATRIST_PASSWORD`. Export those variables in each terminal before starting services. Spring Boot does not load `.env` automatically.

Local login emails and passwords for each role are stored in `.env`:

| Role | Email variable | Password variable |
|---|---|---|
| Patient | `PATIENT_EMAIL` | `PATIENT_PASSWORD` |
| Receptionist | `RECEPTIONIST_EMAIL` | `RECEPTIONIST_PASSWORD` |
| Psychiatrist | `PSYCHIATRIST_EMAIL` | `PSYCHIATRIST_PASSWORD` |
| Administrator | `ADMIN_EMAIL` | `ADMIN_PASSWORD` |

Start services in this order, each in its own terminal, from the repository root:

```bash
mvn -f backend/config-server/pom.xml spring-boot:run
mvn -f backend/discovery-server/pom.xml spring-boot:run
mvn -f backend/api-gateway/pom.xml spring-boot:run
mvn -f backend/user-service/pom.xml spring-boot:run
mvn -f backend/clinic-service/pom.xml spring-boot:run
mvn -f backend/appointment-service/pom.xml spring-boot:run
```

Start the React frontend in another terminal:

```bash
cd frontend
npm install
npm run dev
```

The website runs at http://localhost:5173 and calls the Gateway at `VITE_API_BASE_URL` (`http://localhost:8080`).

Default ports:

| Service | URL |
|---|---|
| Config Server | http://localhost:8888 |
| Eureka | http://localhost:8761 |
| API Gateway | http://localhost:8080 |
| User Service | http://localhost:8081 |
| Clinic Service | http://localhost:8082 |
| Appointment Service | http://localhost:8083 |
| User MySQL | localhost:3307 / `mindcare_user` |
| Clinic MySQL | localhost:3308 / `mindcare_clinic` |
| Appointment MySQL | localhost:3309 / `mindcare_appointment` |

Each data-owning service uses its own MySQL database. For local `dev`, point `USER_DB_PORT`, `CLINIC_DB_PORT`, and `APPOINTMENT_DB_PORT` at the MySQL instances you are using.

Verify:

- Config from GitHub: http://localhost:8888/api-gateway/dev
- Eureka dashboard lists `CONFIG-SERVER`, `API-GATEWAY`, `USER-SERVICE`, `CLINIC-SERVICE`, and `APPOINTMENT-SERVICE`
- Gateway health: http://localhost:8080/actuator/health
- User Service health: http://localhost:8081/actuator/health
- Clinic Service health: http://localhost:8082/actuator/health
- Appointment Service health: http://localhost:8083/actuator/health
- Patient registration: `POST http://localhost:8080/api/auth/register`
- Login: `POST http://localhost:8080/api/auth/login`
- User management (administrator JWT): `GET http://localhost:8080/api/users`
- Receptionist patient lookup (receptionist JWT): `GET http://localhost:8080/api/users?role=PATIENT`
- Patient name lookup (psychiatrist JWT): `GET http://localhost:8080/api/users/{id}`
- Clinic information: `GET http://localhost:8080/api/clinic`
- Psychiatrists: `GET http://localhost:8080/api/psychiatrists`
- Available slots: `GET http://localhost:8080/api/availability/slots?psychiatristId=1&date=2026-12-28`
- Open appointment slots: `GET http://localhost:8080/api/appointments/slots?psychiatristId=1&date=2026-12-31`
- Book appointment (patient JWT): `POST http://localhost:8080/api/appointments`
- Role check: a patient JWT must receive `403` for `GET http://localhost:8080/api/users` and `PATCH http://localhost:8080/api/payments/{id}/verify`

To use a local clone of the config repository instead of GitHub:

```bash
set CONFIG_REPO_URI=file:///C:/Users/yabky/Desktop/EAD-project-yostena-girma-ugr-9994-16-config
```

On PowerShell:

```powershell
$env:CONFIG_REPO_URI="file:///C:/Users/yabky/Desktop/EAD-project-yostena-girma-ugr-9994-16-config"
```

Profiles: `dev` (default) and `docker`. Set `SPRING_PROFILES_ACTIVE=docker` when running in containers.

## Documentation

- [System description](docs/MindCare_System_Description.md)
- [Technical development plan](docs/MindCare_Technical_Development_Plan.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Technology versions](docs/TECHNOLOGY_VERSIONS.md)
- [Dev tools checklist](docs/DEV_TOOLS_CHECKLIST.md)
- [Deployment](DEPLOYMENT.md)

## Current status

**Frontend.** Eureka, Config Server, API Gateway, User Service, Clinic Service, and Appointment Service are in place. The React + Vite frontend provides the public booking page, sign-in, and role portals for patients, receptionists, psychiatrists, and administrators. AI Service is not implemented yet.
