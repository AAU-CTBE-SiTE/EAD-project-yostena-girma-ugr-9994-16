import { FormEvent, useEffect, useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, ApiError, type ClinicInfo, type Fee, type Page, type Psychiatrist, type Slot } from '../api'
import { useAuth } from '../auth'
import { CashIcon, ClockIcon, ReceiptIcon, UploadIcon } from '../components/Icons'
import { AppShell } from '../components/Layout'
import { doctorName, formatDate, formatRange, money, nextDates, portraitFor, specialtyLine } from '../format'

export function BookingPage() {
  const { token, user } = useAuth()
  const navigate = useNavigate()
  const [clinic, setClinic] = useState<ClinicInfo | null>(null)
  const [fee, setFee] = useState<Fee | null>(null)
  const [doctors, setDoctors] = useState<Psychiatrist[]>([])
  const [slots, setSlots] = useState<Record<number, Slot[]>>({})
  const [filter, setFilter] = useState('all')
  const [selectedDoctor, setSelectedDoctor] = useState<Psychiatrist | null>(null)
  const [selectedSlot, setSelectedSlot] = useState<Slot | null>(null)
  const [file, setFile] = useState<File | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    async function load() {
      try {
        const [clinicInfo, currentFee, page] = await Promise.all([
          api<ClinicInfo>('/api/clinic'),
          api<Fee>('/api/clinic/fees/current'),
          api<Page<Psychiatrist>>('/api/psychiatrists?page=0&size=20'),
        ])
        setClinic(clinicInfo)
        setFee(currentFee)
        setDoctors(page.content.filter((doctor) => doctor.active))
        const nextSlots: Record<number, Slot[]> = {}
        await Promise.all(page.content.map(async (doctor) => {
          const collected: Slot[] = []
          for (const date of nextDates(7)) {
            collected.push(...await api<Slot[]>(`/api/appointments/slots?psychiatristId=${doctor.id}&date=${date}`))
          }
          nextSlots[doctor.id] = collected.slice(0, 4)
        }))
        setSlots(nextSlots)
      } catch (err) {
        setError(err instanceof ApiError ? err.message : 'Unable to load clinic booking data')
      } finally {
        setLoading(false)
      }
    }
    void load()
  }, [])

  const specialties = useMemo(() => {
    const names = new Set<string>()
    doctors.forEach((doctor) => doctor.specializations.forEach((item) => names.add(item.name)))
    return ['all', ...names]
  }, [doctors])

  const visibleDoctors = doctors.filter((doctor) =>
    filter === 'all' || doctor.specializations.some((item) => item.name === filter),
  )

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!user || !token) {
      navigate('/login')
      return
    }
    if (!user.roles.includes('PATIENT')) {
      setError('Sign in with a patient account to book a session.')
      return
    }
    if (!selectedDoctor || !selectedSlot) {
      setError('Choose a psychiatrist and a one-hour slot first.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const appointment = await api<{ id: number }>('/api/appointments', {
        method: 'POST',
        body: JSON.stringify({
          psychiatristId: selectedDoctor.id,
          appointmentDate: selectedSlot.date,
          startTime: selectedSlot.startTime,
        }),
      }, token)
      if (file) {
        const body = new FormData()
        body.append('file', file)
        await api(`/api/payments?appointmentId=${appointment.id}`, { method: 'POST', body }, token)
      }
      navigate('/appointments')
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to submit the booking')
    } finally {
      setBusy(false)
    }
  }

  const feeLabel = fee ? money(fee.amount, fee.currency) : '1,500 ETB'

  return (
    <AppShell>
      <section className="wrap hero">
        <div className="hero-grid">
          <div className="hero-copy">
            <div className="kicker">Online Appointment Booking · 60-Min Sessions · {feeLabel}</div>
            <h1>Thoughtful psychiatric care, <em>scheduled with clarity.</em></h1>
            <p className="lede">
              {clinic?.description || 'Browse our licensed psychiatrists, check live one-hour availability, and reserve your consultation online. Upload your payment receipt in one step—our reception team verifies and confirms your visit.'}
            </p>
            <div className="row-actions">
              <a className="btn" href="#booking">Choose a Psychiatrist ↓</a>
              <span className="meta">In-person & confidential care</span>
            </div>
          </div>
          <div className="hero-photo"><img src="/images/clinic.png" alt="MindCare clinic reception" /></div>
        </div>
      </section>

      <section className="band">
        <div className="wrap metrics">
          <div className="metric"><ClockIcon /><div><strong>1-Hour Consultations</strong><p>Every appointment is a full 60-minute private session.</p></div></div>
          <div className="metric"><CashIcon /><div><strong>{feeLabel} Standard Fee</strong><p>Flat consultation rate across all clinic psychiatrists.</p></div></div>
          <div className="metric"><ReceiptIcon /><div><strong>Receipt Verification</strong><p>Upload your transfer screenshot to hold and confirm your slot.</p></div></div>
        </div>
      </section>

      <section className="wrap split" id="booking">
        <div>
          <h2 className="section-title">Select a Psychiatrist & 1-Hour Slot</h2>
          <p className="lede">Choose a specialist and tap an available hour to begin your booking.</p>
          <div className="filters">
            {specialties.map((item) => (
              <button key={item} className={`chip ${filter === item ? 'active' : ''}`} onClick={() => setFilter(item)}>
                {item === 'all' ? 'All Specialists' : item}
              </button>
            ))}
          </div>
          {loading && <p className="loading">Loading psychiatrists and open slots…</p>}
          {error && !loading && doctors.length === 0 && <p className="error-text">{error}</p>}
          {!loading && visibleDoctors.length === 0 && !error && <p className="empty">No psychiatrists are available yet.</p>}
          {visibleDoctors.map((doctor) => (
            <article className="doctor-row" key={doctor.id}>
              <img className="avatar" src={portraitFor(doctor.id)} alt="" />
              <div>
                <strong><Link to={`/psychiatrists/${doctor.id}`}>{doctorName(doctor.firstName, doctor.lastName)}</Link></strong>
                <div className="meta">{specialtyLine(doctor.specializations.map((item) => item.name))}</div>
                <p className="meta">{doctor.bio || 'Licensed psychiatrist providing calm, confidential consultation.'}</p>
                <Link className="linkish" to={`/psychiatrists/${doctor.id}`}>View profile</Link>
                <div className="kicker slot-label">Available 1-hour slots</div>
                <div className="slots">
                  {(slots[doctor.id] || []).length === 0 && <span className="meta">No open slots in the next few days.</span>}
                  {(slots[doctor.id] || []).map((slot) => {
                    const active = selectedSlot?.psychiatristId === doctor.id && selectedSlot.startTime === slot.startTime && selectedSlot.date === slot.date
                    return (
                      <button
                        key={`${slot.date}-${slot.startTime}`}
                        className={`slot ${active ? 'active' : ''}`}
                        onClick={() => { setSelectedDoctor(doctor); setSelectedSlot(slot); setError('') }}
                      >
                        {formatDate(slot.date)} · {formatRange(slot.startTime, slot.endTime)}
                      </button>
                    )
                  })}
                </div>
              </div>
              <div className="doctor-fee">
                <strong>{feeLabel} / hr</strong>
                {clinic?.city || 'Addis Ababa'}
              </div>
            </article>
          ))}
        </div>

        <form className="rail" onSubmit={submit}>
          <div className="rail-head">
            <h3>Your Booking</h3>
            <span className="badge warning">Step 1 of 1</span>
          </div>
          <p className="kicker">Selected session</p>
          {selectedDoctor && selectedSlot ? (
            <div className="soft-panel">
              <strong>{doctorName(selectedDoctor.firstName, selectedDoctor.lastName)}</strong>
              <div className="meta">{specialtyLine(selectedDoctor.specializations.map((item) => item.name))}</div>
              <p>{formatDate(selectedSlot.date)} · {formatRange(selectedSlot.startTime, selectedSlot.endTime)}</p>
            </div>
          ) : <p className="meta">Select a psychiatrist and time slot.</p>}
          <label className="field">Patient Full Name<input value={user ? `${user.firstName} ${user.lastName}` : ''} readOnly placeholder="Sign in to book" /></label>
          <label className="field">Phone or email<input value={user?.phoneNumber || user?.email || ''} readOnly placeholder="Sign in to continue" /></label>
          <label className="field">
            Attach payment receipt ({feeLabel})
            <span className="drop">
              <input type="file" accept="image/png,image/jpeg,application/pdf" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
              <UploadIcon />
              <strong>{file ? file.name : 'Attach bank transfer receipt'}</strong>
              <span>JPG or PNG screenshot</span>
            </span>
          </label>
          <div className="fee-line"><span>1-hour consultation fee</span><strong>{feeLabel}</strong></div>
          {error && doctors.length > 0 && <p className="error-text">{error}</p>}
          <button className="btn full" disabled={busy}>{busy ? 'Submitting…' : 'Submit Booking & Receipt'}</button>
          <p className="tiny" style={{ marginTop: 10 }}>Your slot stays reserved while a receptionist verifies your payment.</p>
        </form>
      </section>

      <section className="band">
        <div className="wrap" style={{ paddingTop: 28 }}>
          <h2>How booking & verification works</h2>
          <p className="lede">Clear steps from selecting your psychiatrist to arriving at the clinic.</p>
          <div className="how-steps">
            <div><div className="kicker">Step 1</div><strong>Choose specialist & hour</strong><p className="meta">Pick a psychiatrist and an open one-hour time slot that fits your schedule.</p></div>
            <div><div className="kicker">Step 2</div><strong>Upload payment proof</strong><p className="meta">Attach a screenshot of your transfer receipt. Your appointment enters pending review.</p></div>
            <div><div className="kicker">Step 3</div><strong>Confirmed & notified</strong><p className="meta">Our receptionist verifies payment and sends a confirmation—or helps you reschedule if availability changes.</p></div>
          </div>
        </div>
      </section>
    </AppShell>
  )
}
