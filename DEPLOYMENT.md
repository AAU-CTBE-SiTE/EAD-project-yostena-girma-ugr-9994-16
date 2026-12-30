# Deployment

## Prerequisites

- Java 21
- Maven 3.9.x
- Node.js 20 LTS
- Docker and Docker Compose
- Access to the config repository: `AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config`
- (Optional for AI) Ollama

See [docs/DEV_TOOLS_CHECKLIST.md](docs/DEV_TOOLS_CHECKLIST.md) and [docs/TECHNOLOGY_VERSIONS.md](docs/TECHNOLOGY_VERSIONS.md).

## Environment variables

1. Copy `.env.example` to `.env`.
2. Set database passwords, JWT secret, and other values.
3. Do not commit `.env`.

Useful infrastructure variables:

- `CONFIG_REPO_URI` – Git URL of the configuration repository
- `CONFIG_SERVER_URI` – Config Server base URL
- `EUREKA_CLIENT_SERVICE_URL` – Eureka default zone
- `SPRING_PROFILES_ACTIVE` – `dev` or `docker`

Secrets must not be stored in Git (main or config repository).

## Local infrastructure startup

Start in this order:

1. Config Server (`8888`)
2. Discovery Server / Eureka (`8761`)
3. API Gateway (`8080`)
4. MySQL database for User Service (`mindcare_user`)
5. User Service (`8081`)
6. MySQL database for Clinic Service (`mindcare_clinic`)
7. Clinic Service (`8082`)
8. MySQL database for Appointment Service (`mindcare_appointment`)
9. Appointment Service (`8083`)

```bash
mvn -f backend/config-server/pom.xml spring-boot:run
mvn -f backend/discovery-server/pom.xml spring-boot:run
mvn -f backend/api-gateway/pom.xml spring-boot:run
mvn -f backend/user-service/pom.xml spring-boot:run
mvn -f backend/clinic-service/pom.xml spring-boot:run
mvn -f backend/appointment-service/pom.xml spring-boot:run
```

User Service requires `JWT_SECRET`, `USER_DB_HOST`, `USER_DB_PORT`, `USER_DB_NAME`, `USER_DB_USER`, and `USER_DB_PASSWORD`. Set `ADMIN_PASSWORD`, `PATIENT_PASSWORD`, `RECEPTIONIST_PASSWORD`, and `PSYCHIATRIST_PASSWORD` to seed the local login accounts. The matching emails are `ADMIN_EMAIL`, `PATIENT_EMAIL`, `RECEPTIONIST_EMAIL`, and `PSYCHIATRIST_EMAIL`.

Clinic Service requires the same `JWT_SECRET` plus `CLINIC_DB_HOST`, `CLINIC_DB_PORT`, `CLINIC_DB_NAME`, `CLINIC_DB_USER`, and `CLINIC_DB_PASSWORD`.

Appointment Service requires the same `JWT_SECRET` plus `APPOINTMENT_DB_HOST`, `APPOINTMENT_DB_PORT`, `APPOINTMENT_DB_NAME`, `APPOINTMENT_DB_USER`, and `APPOINTMENT_DB_PASSWORD`.

Appointment Service calls Clinic Service for psychiatrist profiles, one-hour slots, and fees, and User Service for the signed-in or walk-in patient account. Those calls use Eureka service names, a 2 second connect timeout, and a 3 second read timeout. If Clinic Service or User Service is down, the API returns `503` with a ProblemDetail response instead of creating an incomplete appointment.

Authorization is enforced in each service with JWT roles:

- Patient: own profile, own appointments, own payment proof upload
- Receptionist: walk-in booking, payment review, appointment confirmation
- Psychiatrist: own appointments and own availability
- Administrator: user accounts, clinic settings, and appointment oversight

Health checks:

- http://localhost:8888/actuator/health
- http://localhost:8761/actuator/health
- http://localhost:8080/actuator/health
- http://localhost:8081/actuator/health
- http://localhost:8082/actuator/health
- http://localhost:8083/actuator/health

## Docker Compose

To be documented when Compose and Dockerfiles are added under `docker/` and the repository root.

Expected stack (from the technical plan):

- Frontend, Gateway, User / Clinic / Appointment / AI services
- Eureka, Config Server
- Separate MySQL instances for data-owning services
- Jaeger, Ollama
- Health checks, volumes, and profile-based config (`dev` / `docker`)

`docker` profile hostnames are already prepared in service bootstrap files and the GitHub config repository (`discovery-server`, `config-server`).

## Config Server

Config Server reads from:

`https://github.com/AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config`

Example inspection URLs:

- http://localhost:8888/application/dev
- http://localhost:8888/api-gateway/dev
- http://localhost:8888/discovery-server/docker

Demonstrate config changes by updating a non-secret value in that repository and verifying the effect in a running Config Client.

## Health checks

Infrastructure services expose Actuator health at `/actuator/health`. Compose health checks will be added in the Docker phase.

## CI/CD

GitHub Actions workflow: `.github/workflows/ci.yml` builds and tests the backend Maven modules.
