# ADDIS ABABA UNIVERSITY

![Addis Ababa University seal](ead_md_assets/university_seal.png)

**College of Technology and Built Environment (CTBE)**  
School of Information Technology and Engineering (SiTE)

## COURSE

# Enterprise Application Development

# Final Capstone Project Specification

**Production-Style Microservices with Spring Boot, Spring AI and a React / Next.js Client**

Containerized • CI-Built • Observable • Live Technical Defense

|  |  |
|---|---|
| **Academic Year / Semester** | 2026/Sem I |
| **Project Format** | Individual |
| **Submission Deadline** | [One week before Final Exam Days |
| **Final Demo Date** | One week before Final Exam Days |

![Course Instructor signature](ead_md_assets/instructor_signature.png)

**Course Instructor**

Addis Ababa University • CTBE • School of Information Technology and Engineering (SiTE)

---

*Enterprise Application Development | Final Capstone Project Specification*

## 1. Project Overview

You will design, build, test, containerize and demonstrate a production-style, multi-service system: a Spring Boot microservices backend that includes Spring AI, consumed by a React or Next.js web client. Choose your own title and domain (e.g., fintech/wallet, e-commerce, logistics, healthcare scheduling, property management, edtech, SaaS), but the system must solve a non-trivial problem with real state transitions, role-based access control and meaningful inter-service communication—simple single-table CRUD applications will not be approved.

Every service is built and tested by a GitHub Actions pipeline, runs in Docker, loads its configuration from a Config Server backed by GitHub, and can be followed end to end with distributed tracing. A reviewer must be able to clone your repository, copy `.env.example` to `.env`, and start everything with one `docker compose up`.

## 2. Required Technology Stack

| Layer | Required Technology |
|---|---|
| Frontend | React (Vite) or Next.js; TypeScript encouraged; in a `frontend/` folder of the same repository |
| Edge, Discovery & Config | Spring Cloud Gateway, Eureka, Spring Cloud Config Server backed by a GitHub repository |
| Services & Data | Spring Boot 3.x/4.x, Java 21 (17 minimum); Spring Data JPA with PostgreSQL/MySQL, database per service |
| AI | Spring AI with Ollama (or a cloud LLM) |
| Docs & Observability | Springdoc OpenAPI; OpenTelemetry traces to Jaeger or Zipkin; Spring Boot Actuator |
| Delivery | Docker + Docker Compose; GitHub Actions CI |

## 3. Mandatory Technical Requirements

### A. Microservices Architecture

- **Bounded Contexts:** At least 3 independent Spring Boot services (e.g., `auth-user-service`, `core-domain-service`, `ai-service`).
- **Gateway & Discovery:** All client traffic, including the frontend, goes through Spring Cloud Gateway; services register with Eureka and call each other via OpenFeign or RestClient with timeouts/fallbacks. In Compose, only the Gateway and frontend publish ports.

### B. Data Persistence & Business Logic

- **Data:** Spring Data JPA/Hibernate with PostgreSQL or MySQL (MongoDB for one service if justified), each service owning its own database; non-trivial relationships, pagination/filtering, and correct `@Transactional` boundaries.
- **DTOs:** Never expose JPA entities in controllers; use Request/Response DTOs or records.

### C. Security

- **Auth & RBAC:** Stateless JWT with Spring Security and BCrypt; at least two roles (e.g., ADMIN, USER) enforced at the Gateway or service level.
- **CORS & Secrets:** Configure CORS once, at the Gateway, for your frontend origin only. JWT keys, DB passwords and API keys never appear in code, the config repository, a Docker image or the frontend bundle.

---

*Enterprise Application Development | Final Capstone Project Specification*

## D. Spring AI Integration

- **Requirement:** A dedicated Spring AI service using Ollama (or OpenAI/Gemini) that works on your real application data and is usable from the frontend—not a generic chatbot. Use at least one of: tool/function calling over your services, structured output (`.entity()` / BeanOutputConverter), or RAG over your stored data. Section 4 shows the expected result.

## E. API Quality, Testing & Observability

- **Validation & Errors:** `@Valid` on all incoming DTOs and a central `@RestControllerAdvice` returning structured errors (ProblemDetail recommended).
- **API Docs:** Springdoc OpenAPI in every service, with descriptions and a JWT security scheme, aggregated into one Swagger UI at the Gateway; plus an exported Postman Collection.
- **Tracing:** Every service exports OpenTelemetry traces over OTLP to Jaeger/Zipkin; one user action appears as one trace (Gateway → service → downstream call → DB), and logs include the traceId.
- **Testing & Health:** JUnit 5 + Mockito unit tests and 2–3 integration tests (Testcontainers encouraged), all run in CI; Actuator health and metrics endpoints.

## F. Frontend Integration (React or Next.js)

- **Access:** Calls go only through the Gateway, with the base URL from an environment variable (`VITE_API_BASE_URL` / `NEXT_PUBLIC_API_BASE_URL`).
- **Features:** Login/logout, protected routes and role-aware UI; the main business workflow end to end (create → state changes → paginated, filterable list → detail); a screen for the AI feature; loading, empty and error states showing the backend's error messages. Be ready to justify your token-storage choice.

## G. Containerization, Configuration & Delivery

- **Docker:** A multi-stage Dockerfile per service (slim JRE runtime, non-root user) and for the frontend; one `docker-compose.yml` that starts all databases, Config Server, Eureka, Gateway, services, frontend, Jaeger and Ollama, using healthchecks and named volumes.
- **Profiles & Central Config:** At least dev and docker Spring profiles selected via `SPRING_PROFILES_ACTIVE`. A Spring Cloud Config Server reads per-service, per-profile files from a separate GitHub config repository; in the demo you will change a value there and show the service pick it up.
- **Credentials:** All secrets come from environment variables via a git-ignored `.env` with a committed `.env.example`; config files use placeholders like `${DB_PASSWORD}`; CI secrets are GitHub Actions encrypted secrets.
- **CI (GitHub Actions):** `.github/workflows/ci.yml` with build → test → package (compile, run tests and upload reports, build Docker images). Run only on pushes to main and pull requests, cache Maven dependencies, and build images only on main—minutes are shared by the class. Must be green on the final commit.
- **Deployment Guide:** `DEPLOYMENT.md` with prerequisites, environment variables, one-command start-up, the URLs to open, seeded test users, troubleshooting and teardown.

---

*Enterprise Application Development | Final Capstone Project Specification*

## 4. Spring AI + Ollama: Expected End Result

Figure 1 shows the quality bar using a fictional wallet app. Your domain will differ; the shape should not: the user asks in plain language, the model calls your services as tools, and the answer is grounded in that user's real data.

![Figure 1. Sample (ideal) AI Assistant: React/Next.js → Gateway → ai-service (Spring AI ChatClient + @Tool methods) → Ollama (llama3.1:8b), with the tool calls shown on the right.](ead_md_assets/spring_ai_assistant_figure.png)

*Figure 1. Sample (ideal) AI Assistant: React/Next.js → Gateway → ai-service (Spring AI ChatClient + @Tool methods) → Ollama (llama3.1:8b), with the tool calls shown on the right.*

- **Grounded and user-scoped:** every figure comes from `@Tool` methods calling your services via OpenFeign with the caller's forwarded JWT, so users only ever see their own data.
- **Structured and transparent:** text plus a table and a link to the real entity, with the tool calls visible in the UI or logs and the request traceable in Jaeger.
- **Ollama setup:** runs in Compose (`ollama/ollama`, named volume); pick a model that supports tool calling (e.g., `llama3.1`, `qwen2.5/qwen3`)—many don't; set `spring.ai.ollama.base-url` per profile; add a timeout and a clear error when the model is slow or down.

---

*Enterprise Application Development | Final Capstone Project Specification*

## 5. Policy on AI Coding Assistants

You may use AI coding assistants (Copilot, Claude, ChatGPT, Cursor, etc.), but you are 100% responsible for every line you submit.

1. **Incremental Git History:** steady commits across the 8 weeks; one or two last-minute dumps will be penalized or rejected.
2. **No Black-Box Code:** you must explain every annotation, property, query, security filter, Dockerfile line, Compose setting and CI job.
3. **Live Defense:** (a) trace a request from a frontend click to the database/Spring AI and show it in Jaeger; (b) change a value in the GitHub config repository and show it take effect; (c) explain your design trade-offs; (d) make a 5–10 minute code change or bug fix without AI tools.

## 6. Repository & Submission

Create your repository in Week 1 inside the GitHub organization AAU-CTBE-SiTE (https://github.com/AAU-CTBE-SiTE) and submit its link and the config repository link by [One week before Final Exam Days]. Repositories outside the organization or not following the naming convention will not be assessed.

**Format:** `EAD-project-<firstname>-<lastname>-<id>` · Example: ID UGR/1742/15 → `EAD-project-abebe-kebede-ugr-1742-15`

**Rules:** keep `EAD-project-` exactly; names and ID in lowercase; hyphens only; replace each / in your ID with -.  
**Config repository:** same name plus `-config`. Teams: use the leader's name and ID and add all members as collaborators.

The repository must contain:

- All services and the frontend with incremental history; each Dockerfile and `.dockerignore`, `docker-compose.yml`, `.env.example`, and `.github/workflows/ci.yml`.
- `README.md`: architecture diagram (frontend, Gateway, Config Server, Eureka, services, databases, Jaeger, LLM), quick start, environment variables, test users per role, and a CI status badge; plus `DEPLOYMENT.md`.
- API docs: Swagger UI URL, an OpenAPI JSON per service, and a Postman collection including the AI endpoints; plus a screenshot of one end-to-end Jaeger trace.
