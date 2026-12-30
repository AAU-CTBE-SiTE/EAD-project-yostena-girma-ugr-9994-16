import { FormEvent, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError } from '../api'
import { useAuth } from '../auth'
import { EyeIcon, LockIcon, MailIcon } from '../components/Icons'
import { Brand } from '../components/Layout'

export function SignInPage() {
  const { login, register, logout } = useAuth()
  const navigate = useNavigate()
  const [mode, setMode] = useState<'signin' | 'register'>('signin')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [phoneNumber, setPhoneNumber] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      if (mode === 'register') {
        await register({ firstName, lastName, email, password, phoneNumber })
      }
      const user = await login(email, password)
      if (!user.roles.includes('PATIENT')) {
        logout()
        setError('This sign-in is for patients. Clinic staff should use the Staff Portal link.')
        return
      }
      navigate('/appointments')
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
          <Link className="back-link desktop-only" to="/">← Back to Clinic & Booking</Link>
          <Link className="back-link mobile-only" to="/">← Clinic</Link>
        </div>
      </header>
      <main className="auth-main">
        <img className="plant" src="/images/plant.png" alt="" />
        <form className="auth-card" onSubmit={onSubmit}>
          <div className="kicker">Patient Portal</div>
          <h1>Welcome back, <em>sign in.</em></h1>
          <p className="lede">Access your appointments, payment status, and booking history.</p>
          <div className="tabs">
            <button type="button" className={mode === 'signin' ? 'active' : ''} onClick={() => { setMode('signin'); setError('') }}>Sign In</button>
            <button type="button" className={mode === 'register' ? 'active' : ''} onClick={() => { setMode('register'); setError('') }}>Create Account</button>
          </div>
          {mode === 'register' && (
            <>
              <label className="field">First name<input value={firstName} onChange={(e) => setFirstName(e.target.value)} required /></label>
              <label className="field">Last name<input value={lastName} onChange={(e) => setLastName(e.target.value)} required /></label>
              <label className="field">Phone number<input value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} /></label>
            </>
          )}
          <label className="field">
            Email or phone number
            <span className="icon-input">
              <span className="leading"><MailIcon /></span>
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Enter your email" required />
            </span>
          </label>
          <label className="field">
            <span style={{ display: 'flex', justifyContent: 'space-between' }}>
              Password
              <button type="button" className="linkish" onClick={() => setError('Please contact the clinic administrator to reset a password.')}>
                <span className="desktop-only">Forgot password?</span>
                <span className="mobile-only">Forgot?</span>
              </button>
            </span>
            <span className="icon-input">
              <span className="leading"><LockIcon /></span>
              <input type={showPassword ? 'text' : 'password'} value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Enter your password" required minLength={8} />
              <button type="button" className="password-toggle" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>
                <EyeIcon />
              </button>
            </span>
          </label>
          {error && <p className="error-text">{error}</p>}
          <button className="btn full" disabled={busy}>
            {busy ? 'Please wait…' : mode === 'signin' ? 'Sign in to MindCare' : 'Create account'}
          </button>
          <p className="meta auth-note">
            Clinic staff should use the <Link className="linkish" to="/staff/login">Staff Portal</Link> sign-in links.
          </p>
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
