# Deployment

> Placeholder – detailed deployment steps will be completed when Docker Compose and service configuration are ready.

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

Secrets must not be stored in Git (main or config repository).

## Docker Compose

To be documented when Compose and Dockerfiles are added under `docker/` and the repository root.

Expected stack (from the technical plan):

- Frontend, Gateway, User / Clinic / Appointment / AI services
- Eureka, Config Server
- Separate MySQL instances for data-owning services
- Jaeger, Ollama
- Health checks, volumes, and profile-based config (`dev` / `docker`)

## Config Server

Config Server will read from:

`https://github.com/AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config`

Demonstrate config changes by updating a value in that repository and verifying the effect in a running service (documented later).

## Health checks

Actuator health endpoints and Compose health checks will be documented here once services exist.

## CI/CD

GitHub Actions workflow: `.github/workflows/ci.yml` (skeleton on Day 1; build/test/image steps filled in later).
