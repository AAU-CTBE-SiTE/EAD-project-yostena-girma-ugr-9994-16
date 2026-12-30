# MindCare frontend

React + Vite + TypeScript client for MindCare. All API calls go through the Gateway at `VITE_API_BASE_URL`.

```bash
cd frontend
copy .env.example .env
npm install
npm run dev
```

Open http://localhost:5173

- Patient sign-in: http://localhost:5173/login
- Staff portal: http://localhost:5173/staff/login
- Receptionist: http://localhost:5173/staff/reception/login
- Psychiatrist: http://localhost:5173/staff/psychiatrist/login
- Administrator: http://localhost:5173/staff/admin/login
