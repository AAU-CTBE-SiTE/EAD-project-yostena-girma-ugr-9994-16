# Docker

This folder will hold Docker-related assets for MindCare (multi-stage Dockerfiles and supporting scripts).

Per the technical development plan, each Spring Boot service and the React frontend will get its own Dockerfile. Docker Compose at the repository root will orchestrate:

- React frontend
- API Gateway
- User, Clinic, Appointment, and AI services
- Eureka Server
- Config Server
- Separate MySQL databases for data-owning services
- Jaeger
- Ollama

Dockerfiles and Compose configuration will be added in a later phase. Day 1 only reserves this folder.
