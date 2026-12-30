import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, ApiError, type ClinicInfo, type Fee } from '../api'
import { AppShell } from '../components/Layout'
import { money } from '../format'

export function ClinicPage() {
  const [clinic, setClinic] = useState<ClinicInfo | null>(null)
  const [fee, setFee] = useState<Fee | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([api<ClinicInfo>('/api/clinic'), api<Fee>('/api/clinic/fees/current')])
      .then(([clinicInfo, currentFee]) => {
        setClinic(clinicInfo)
        setFee(currentFee)
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Unable to load clinic information'))
  }, [])

  return (
    <AppShell>
      <section className="wrap hero">
        <div className="kicker">Clinic & Fees</div>
        <h1>{clinic?.name || 'MindCare Psychiatric Clinic'}</h1>
        {error && <p className="error-text">{error}</p>}
        {!clinic && !error && <p className="loading">Loading clinic information…</p>}
        {clinic && <p className="lede">{clinic.description}</p>}
      </section>
      {clinic && (
        <section className="wrap clinic-grid">
          <div>
            <article className="record-row plain">
              <div>
                <div className="kicker">Address</div>
                <strong>{clinic.address}, {clinic.city}</strong>
              </div>
            </article>
            <article className="record-row plain">
              <div>
                <div className="kicker">Contact</div>
                <strong>{clinic.phoneNumber} · {clinic.email}</strong>
              </div>
            </article>
            <article className="record-row plain">
              <div>
                <div className="kicker">Opening hours</div>
                <strong>{clinic.openingHours}</strong>
              </div>
            </article>
          </div>
          <aside className="info-card">
            <div className="kicker">Standard consultation</div>
            <h2 style={{ margin: '8px 0 12px' }}>{fee ? money(fee.amount, fee.currency) : '—'}</h2>
            <p className="lede">Every visit is a private one-hour session. Payment is verified by reception before the appointment is confirmed.</p>
            <Link className="btn" to="/" style={{ marginTop: 18 }}>Book a 1-Hour Session</Link>
          </aside>
        </section>
      )}
    </AppShell>
  )
}
