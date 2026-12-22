# MindCare – Technology Versions

Pinned versions. Spring Boot and Spring Cloud versions must stay on a compatible release train.

| Area | Technology | Version |
|---|---|---|
| Language (backend) | Java | 21 LTS |
| Framework | Spring Boot | 3.4.12 |
| Cloud | Spring Cloud | 2024.0.3 |
| Build | Maven | 3.9.x |
| Language (frontend) | Node.js | 20 LTS |
| UI | React | 18.x |
| Bundler | Vite | 6.x |
| Typing | TypeScript | 5.x |
| Database | MySQL | 8.x |
| Auth | Spring Security + JWT | as provided by Spring Boot 3.4.x |
| Password hashing | BCrypt | via Spring Security |
| API docs | Springdoc OpenAPI | pin when business services are created (3.x line for Boot 3) |
| AI | Spring AI + Ollama | pin at AI phase (Spring AI major compatible with Boot 3.4) |
| Monitoring | Spring Boot Actuator | included with Boot |
| Tracing | OpenTelemetry + Jaeger | pin at monitoring phase (OTLP exporter) |
| Containers | Docker + Docker Compose | current stable |
| CI/CD | GitHub Actions | `ubuntu-latest` runners |

## Compatibility notes

- Spring Cloud 2024.0.3 (Moorgate) is the release train that supports Spring Boot 3.4.x.
- Prefer Temurin/OpenJDK 21 for local and CI builds.
- Keep secrets out of Git; versions here are non-secret build targets only.

Frontend versions will be locked in `package.json` when the Vite app is scaffolded.
