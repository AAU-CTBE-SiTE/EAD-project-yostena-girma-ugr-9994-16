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

## Run infrastructure (Day 2)

Requirements: Java 21, Maven 3.9.x, network access to the GitHub config repository.

Start services in this order, each in its own terminal, from the repository root:

```bash
mvn -f backend/config-server/pom.xml spring-boot:run
mvn -f backend/discovery-server/pom.xml spring-boot:run
mvn -f backend/api-gateway/pom.xml spring-boot:run
```

Default ports:

| Service | URL |
|---|---|
| Config Server | http://localhost:8888 |
| Eureka | http://localhost:8761 |
| API Gateway | http://localhost:8080 |

Verify:

- Config from GitHub: http://localhost:8888/api-gateway/dev
- Eureka dashboard lists `CONFIG-SERVER` and `API-GATEWAY`
- Gateway health: http://localhost:8080/actuator/health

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

**Day 2 – Spring Cloud infrastructure.** Eureka, Config Server (GitHub-backed), and API Gateway are implemented with `dev` / `docker` profiles. Business microservices and the React frontend are not implemented yet.
