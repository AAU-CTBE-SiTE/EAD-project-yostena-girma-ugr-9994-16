# Postman

Import `MindCare.postman_collection.json` and send requests through the API Gateway at `http://localhost:8080`.

Set collection variables:

- `baseUrl` – Gateway URL
- `adminEmail` / `adminPassword` – seeded administrator credentials
- `adminToken` – filled after administrator login
- `patientToken` – filled after patient login
- `psychiatristEmail` / `psychiatristPassword` / `psychiatristToken` / `psychiatristUserId` / `psychiatristId` – used by Clinic and Appointment Service requests
- `receptionistToken` / `appointmentId` / `paymentId` – used by Appointment Service requests
