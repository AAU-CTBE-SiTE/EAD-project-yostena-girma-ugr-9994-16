# MindCare – Architecture

High-level architecture for the Psychiatric Clinic Appointment Management System. Details follow [MindCare_Technical_Development_Plan.md](MindCare_Technical_Development_Plan.md) §3.

## Diagram

```mermaid
flowchart TD
  frontend[React_Vite_Frontend]
  gateway[Spring_Cloud_Gateway]
  userSvc[User_Service]
  clinicSvc[Clinic_Service]
  apptSvc[Appointment_Service]
  aiSvc[AI_Service]
  userDb[(User_DB)]
  clinicDb[(Clinic_DB)]
  apptDb[(Appointment_DB)]
  springAi[Spring_AI]
  ollama[Ollama]
  eureka[Eureka_Server]
  config[Config_Server]
  jaeger[Jaeger]
  configRepo[GitHub_Config_Repo]

  frontend --> gateway
  gateway --> userSvc
  gateway --> clinicSvc
  gateway --> apptSvc
  gateway --> aiSvc
  userSvc --> userDb
  clinicSvc --> clinicDb
  apptSvc --> apptDb
  aiSvc --> springAi
  springAi --> ollama
  aiSvc -->|"tool calls via API"| apptSvc
  aiSvc -->|"tool calls via API"| clinicSvc
  userSvc -.-> eureka
  clinicSvc -.-> eureka
  apptSvc -.-> eureka
  aiSvc -.-> eureka
  gateway -.-> eureka
  config --> configRepo
  userSvc -.-> config
  clinicSvc -.-> config
  apptSvc -.-> config
  aiSvc -.-> config
  gateway -.-> config
  gateway -.-> jaeger
  userSvc -.-> jaeger
  clinicSvc -.-> jaeger
  apptSvc -.-> jaeger
  aiSvc -.-> jaeger
```

## Text overview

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
                                                    AI Service
                                                          |
                                                     Spring AI
                                                          |
                                                        Ollama

Supporting infrastructure:
- Eureka Server
- Config Server  -->  separate GitHub config repository
- Jaeger (OpenTelemetry)
```

## Design rules

- Frontend talks to the backend only through the API Gateway.
- Each data-owning business service owns its own MySQL database.
- Services communicate via REST (OpenFeign or RestClient); no cross-service database access or foreign keys.
- Config Server loads configuration from `AAU-CTBE-SiTE/EAD-project-yostena-girma-ugr-9994-16-config`.
- The AI assistant must use real data from Appointment and Clinic services via tool/function calling.
- Authorization is enforced in the backend with JWT and role-based access (Patient, Receptionist, Psychiatrist, Administrator).
