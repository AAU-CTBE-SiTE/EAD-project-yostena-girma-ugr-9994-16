import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError, type Fee, type Psychiatrist, type Slot } from '../api'
import { AppShell } from '../components/Layout'
import { doctorName, formatDate, formatRange, money, nextDates, portraitFor, specialtyLine } from '../format'

export function PsychiatristProfilePage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [doctor, setDoctor] = useState<Psychiatrist | null>(null)
  const [fee, setFee] = useState<Fee | null>(null)
  const [slots, setSlots] = useState<Slot[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    async function load() {
      if (!id) return
      setLoading(true)
      try {
        const profile = await api<Psychiatrist>(`/api/psychiatrists/${id}`)
        setDoctor(profile)
        setFee(await api<Fee>(`/api/clinic/fees/current?psychiatristId=${profile.id}`))
        const collected: Slot[] = []
        for (const date of nextDates(7)) {
          collected.push(...await api<Slot[]>(`/api/appointments/slots?psychiatristId=${profile.id}&date=${date}`))
        }
        setSlots(collected)
      } catch (err) {
        setError(err instanceof ApiError ? err.message : 'Unable to load this psychiatrist profile')
      } finally {
        setLoading(false)
      }
    }
    void load()
  }, [id])

  return (
    <AppShell>
      <section className="wrap hero">
        <div className="kicker">Psychiatrist Profile</div>
        {loading && <p className="loading">Loading psychiatrist profile…</p>}
        {error && <p className="error-text">{error}</p>}
        {doctor && (
          <div className="hero-grid">
            <div className="hero-copy">
              <div className="portal-identity">
                <img className="avatar" src={portraitFor(doctor.id)} alt="" />
                <div>
                  <h1>{doctorName(doctor.firstName, doctor.lastName)}</h1>
                  <p className="meta">{specialtyLine(doctor.specializations.map((item) => item.name))}</p>
                </div>
              </div>
              <p className="lede">{doctor.bio || 'Licensed psychiatrist providing calm, confidential consultation.'}</p>
              <p className="meta">License {doctor.licenseNumber}{doctor.phoneNumber ? ` · ${doctor.phoneNumber}` : ''}</p>
              <div className="row-actions">
                <button className="btn" onClick={() => navigate('/')}>Book a 1-Hour Session</button>
                <Link className="btn-outline" to="/">Back to psychiatrist list</Link>
              </div>
            </div>
            <aside className="info-card">
              <div className="kicker">Consultation fee</div>
              <h2 style={{ margin: '8px 0 12px' }}>{fee ? money(fee.amount, fee.currency) : '—'}</h2>
              <p className="lede">Open hours for the next 7 days. Choose a slot on the booking page to reserve it.</p>
              <div className="stack" style={{ marginTop: 16 }}>
                {slots.length === 0 && <p className="empty">No open slots in the next few days.</p>}
                {slots.slice(0, 8).map((slot) => (
                  <button key={`${slot.date}-${slot.startTime}`} className="slot" onClick={() => navigate('/')}>
                    {formatDate(slot.date)} · {formatRange(slot.startTime, slot.endTime)}
                  </button>
                ))}
              </div>
            </aside>
          </div>
        )}
      </section>
    </AppShell>
  )
}
