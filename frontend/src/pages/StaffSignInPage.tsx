import { FormEvent, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError, type Role } from '../api'
import { useAuth } from '../auth'
import { EyeIcon, LockIcon, MailIcon } from '../components/Icons'
import { Brand } from '../components/Layout'

type StaffPortal = {
  role: Role
  path: string
  kicker: string
  title: string
  lede: string
  home: string
}

export const STAFF_PORTALS: Record<'reception' | 'psychiatrist' | 'admin', StaffPortal> = {
  reception: {
    role: 'RECEPTIONIST',
    path: '/staff/reception/login',
    kicker: 'Receptionist Portal',
    title: 'Receptionist sign in.',
    lede: 'Verify payments, confirm visits, and register walk-in patients.',
    home: '/staff/reception',
  },
  psychiatrist: {
    role: 'PSYCHIATRIST',
    path: '/staff/psychiatrist/login',
    kicker: 'Psychiatrist Portal',
    title: 'Psychiatrist sign in.',
    lede: 'Review assigned appointments and manage your open hours.',
    home: '/staff/psychiatrist',
  },
  admin: {
    role: 'ADMINISTRATOR',
    path: '/staff/admin/login',
    kicker: 'Administrator Portal',
    title: 'Administrator sign in.',
    lede: 'Manage staff accounts, clinic fees, and operational insights.',
    home: '/staff/admin',
  },
}

export function StaffPortalPage() {
  return (
    <div className="auth-page">
      <header className="topbar">
        <div className="wrap topbar-inner">
          <Brand />
          <Link className="back-link" to="/">← Back to Clinic & Booking</Link>
        </div>
      </header>
      <main className="auth-main">
        <img className="plant" src="/images/plant.png" alt="" />
        <div className="auth-card">
          <div className="kicker">Staff Portal</div>
          <h1>Clinic staff, <em>sign in here.</em></h1>
          <p className="lede">Receptionists, psychiatrists, and administrators use the sign-in link for their own workspace.</p>
          <div className="stack" style={{ marginTop: 20 }}>
            <Link className="btn full" to={STAFF_PORTALS.reception.path}>Receptionist Sign In</Link>
            <Link className="btn-outline full" to={STAFF_PORTALS.psychiatrist.path}>Psychiatrist Sign In</Link>
            <Link className="btn-outline full" to={STAFF_PORTALS.admin.path}>Administrator Sign In</Link>
          </div>
          <p className="meta auth-note">Patients should use <Link className="linkish" to="/login">Patient Sign In</Link>.</p>
        </div>
      </main>
      <footer className="footer">
        <div className="wrap footer-inner">
          <span>MindCare Psychiatric Clinic · Staff Portal</span>
          <span>Open Mon – Sat, 8:30 AM – 5:30 PM</span>
        </div>
      </footer>
    </div>
  )
}

export function StaffSignInPage({ portal }: { portal: keyof typeof STAFF_PORTALS }) {
  const config = STAFF_PORTALS[portal]
  const { login, logout } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const user = await login(email, password)
      if (!user.roles.includes(config.role)) {
        logout()
        setError(`This sign-in is for ${config.kicker.toLowerCase()} accounts only.`)
        return
      }
      navigate(config.home)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to continue')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-page">
      <header className="topbar">
        <div className="wrap topbar-inner">
          <Brand />
          <Link className="back-link" to="/staff/login">← Staff Portal</Link>
        </div>
      </header>
      <main className="auth-main">
        <img className="plant" src="/images/plant.png" alt="" />
        <form className="auth-card" onSubmit={onSubmit}>
          <div className="kicker">{config.kicker}</div>
          <h1>{config.title.split(' ')[0]} <em>sign in.</em></h1>
          <p className="lede">{config.lede}</p>
          <label className="field">
            Staff email
            <span className="icon-input">
              <span className="leading"><MailIcon /></span>
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Enter your staff email" required />
            </span>
          </label>
          <label className="field">
            Password
            <span className="icon-input">
              <span className="leading"><LockIcon /></span>
              <input type={showPassword ? 'text' : 'password'} value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Enter your password" required minLength={8} />
              <button type="button" className="password-toggle" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>
                <EyeIcon />
              </button>
            </span>
          </label>
          {error && <p className="error-text">{error}</p>}
          <button className="btn full" disabled={busy}>{busy ? 'Please wait…' : 'Sign in'}</button>
          <p className="meta auth-note">Staff credentials are issued by the clinic administrator.</p>
        </form>
      </main>
      <footer className="footer">
        <div className="wrap footer-inner">
          <span>MindCare Psychiatric Clinic · Confidential Portal</span>
          <span>Open Mon – Sat, 8:30 AM – 5:30 PM</span>
        </div>
      </footer>
    </div>
  )
}
