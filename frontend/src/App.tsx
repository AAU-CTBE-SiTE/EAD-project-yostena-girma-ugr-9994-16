import { Link, Navigate, Route, Routes } from 'react-router-dom'
import type { ReactNode } from 'react'
import type { Role } from './api'
import { homeFor, useAuth } from './auth'
import { AdminPage } from './pages/AdminPage'
import { BookingPage } from './pages/BookingPage'
import { ClinicPage } from './pages/ClinicPage'
import { PatientDashboard } from './pages/PatientDashboard'
import { PsychiatristPage } from './pages/PsychiatristPage'
import { PsychiatristProfilePage } from './pages/PsychiatristProfilePage'
import { ReceptionPage } from './pages/ReceptionPage'
import { SignInPage } from './pages/SignInPage'
import { StaffPortalPage, StaffSignInPage } from './pages/StaffSignInPage'

function NotFoundPage() {
  return (
    <div className="auth-page">
      <main className="auth-main">
        <div className="auth-card">
          <div className="kicker">MindCare</div>
          <h1>This page is not available.</h1>
          <p className="lede">Use the clinic site, patient sign-in, or a staff sign-in link.</p>
          <div className="stack" style={{ marginTop: 20 }}>
            <Link className="btn full" to="/">Back to Clinic & Booking</Link>
            <Link className="btn-outline full" to="/login">Patient Sign In</Link>
            <Link className="btn-outline full" to="/staff/login">Staff Portal</Link>
          </div>
        </div>
      </main>
    </div>
  )
}

function RequireAuth({ children, roles, loginPath }: { children: ReactNode; roles?: Role[]; loginPath: string }) {
  const { user } = useAuth()
  if (!user) return <Navigate to={loginPath} replace />
  if (roles && !roles.some((role) => user.roles.includes(role))) return <Navigate to={homeFor(user)} replace />
  return children
}

export default function App() {
  const { user } = useAuth()
  return (
    <Routes>
      <Route path="/" element={<BookingPage />} />
      <Route path="/clinic" element={<ClinicPage />} />
      <Route path="/psychiatrists/:id" element={<PsychiatristProfilePage />} />
      <Route path="/login" element={<SignInPage />} />
      <Route path="/appointments" element={<RequireAuth roles={['PATIENT']} loginPath="/login"><PatientDashboard /></RequireAuth>} />
      <Route path="/staff" element={<Navigate to={user ? homeFor(user) : '/staff/login'} replace />} />
      <Route path="/staff/login" element={<StaffPortalPage />} />
      <Route path="/staff/reception/login" element={<StaffSignInPage portal="reception" />} />
      <Route path="/staff/psychiatrist/login" element={<StaffSignInPage portal="psychiatrist" />} />
      <Route path="/staff/admin/login" element={<StaffSignInPage portal="admin" />} />
      <Route path="/staff/reception" element={<RequireAuth roles={['RECEPTIONIST', 'ADMINISTRATOR']} loginPath="/staff/reception/login"><ReceptionPage /></RequireAuth>} />
      <Route path="/staff/psychiatrist" element={<RequireAuth roles={['PSYCHIATRIST', 'ADMINISTRATOR']} loginPath="/staff/psychiatrist/login"><PsychiatristPage /></RequireAuth>} />
      <Route path="/staff/admin" element={<RequireAuth roles={['ADMINISTRATOR']} loginPath="/staff/admin/login"><AdminPage /></RequireAuth>} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}
