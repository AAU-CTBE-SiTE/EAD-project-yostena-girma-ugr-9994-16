import type { ReactNode } from 'react'
import { Link, NavLink, useLocation } from 'react-router-dom'
import { homeFor, useAuth } from '../auth'
import { initials } from '../format'
import { LeafIcon } from './Icons'

export function Brand() {
  return (
    <Link to="/" className="brand">
      <span className="brand-mark" aria-hidden="true">
        <LeafIcon />
      </span>
      <span>
        <strong>MindCare</strong>
        <span>Psychiatric Clinic</span>
      </span>
    </Link>
  )
}

export function SiteHeader() {
  const { user, logout } = useAuth()
  const location = useLocation()
  const staffActive = location.pathname.startsWith('/staff')
  const appointmentsActive = location.pathname.startsWith('/appointments')

  return (
    <header className="topbar">
      <div className="wrap topbar-inner">
        <Brand />
        <nav className="nav desktop-only">
          <NavLink to="/" end className={({ isActive }) => isActive ? 'active' : undefined}>Book Session</NavLink>
          <NavLink to="/appointments" className={appointmentsActive ? 'active' : undefined}>My Appointments</NavLink>
          <NavLink to="/clinic" className={({ isActive }) => isActive ? 'active' : undefined}>Clinic & Fees</NavLink>
          <NavLink to={user && !user.roles.includes('PATIENT') ? homeFor(user) : '/staff/login'} className={staffActive ? 'active' : undefined}>Staff Portal</NavLink>
        </nav>
        <div className="header-actions desktop-only">
          {user ? (
            <button className="btn-outline" onClick={logout}>Sign out</button>
          ) : (
            <Link className="btn-outline" to="/login">Patient Sign In</Link>
          )}
        </div>
        <div className="header-actions mobile-only">
          <Link className="btn-outline compact" to="/">Book</Link>
          {user ? (
            <Link className="btn-outline compact" to={homeFor(user)}>
              {initials(user.firstName, user.lastName) || user.firstName}
            </Link>
          ) : (
            <Link className="btn-outline compact" to="/login">Sign In</Link>
          )}
        </div>
      </div>
    </header>
  )
}

export function SiteFooter() {
  return (
    <footer className="footer">
      <div className="wrap footer-inner">
        <div>
          <strong>MindCare Psychiatric Clinic</strong>
          <div>Open Monday – Saturday, 8:30 AM – 5:30 PM</div>
        </div>
        <div className="footer-links desktop-only">
          <Link to="/">Book Appointment</Link>
          <Link to="/appointments">Track Status</Link>
          <Link to="/staff/login">Receptionist & Staff Portal</Link>
        </div>
        <div className="footer-links mobile-only">
          <Link to="/">Book Session</Link>
          <Link to="/login">Patient Sign In</Link>
          <Link to="/staff/login">Staff Portal</Link>
        </div>
      </div>
    </footer>
  )
}

export function AppShell({ children, plant = false }: { children: ReactNode; plant?: boolean }) {
  return (
    <div className="page">
      <SiteHeader />
      {plant && <img className="page-plant" src="/images/plant.png" alt="" />}
      {children}
      <SiteFooter />
    </div>
  )
}

export function Modal({ children, onClose }: { children: ReactNode; onClose: () => void }) {
  return (
    <div className="modal-backdrop" onClick={onClose} role="presentation">
      <div className="auth-card modal-card" onClick={(event) => event.stopPropagation()} role="dialog">
        {children}
      </div>
    </div>
  )
}
