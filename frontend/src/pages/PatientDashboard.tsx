import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, apiBlob, ApiError, type Appointment, type Page, type PaymentProof, type Psychiatrist, type Slot } from '../api'
import { useAuth } from '../auth'
import { BellIcon, CalendarIcon, HourglassIcon } from '../components/Icons'
import { AppShell } from '../components/Layout'
import { doctorName, formatDate, formatRange, money, nextDates, portraitFor, specialtyLine, statusClass, statusLabel } from '../format'

export function PatientDashboard() {
  const { token, user } = useAuth()
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [doctors, setDoctors] = useState<Record<number, Psychiatrist>>({})
  const [proofs, setProofs] = useState<Record<number, PaymentProof[]>>({})
  const [filter, setFilter] = useState('all')
  const [selected, setSelected] = useState<Appointment | null>(null)
  const [slots, setSlots] = useState<Slot[]>([])
  const [newSlot, setNewSlot] = useState<Slot | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  async function load() {
    if (!token) return
    setLoading(true)
    try {
      const page = await api<Page<Appointment>>('/api/appointments?page=0&size=50', {}, token)
      setAppointments(page.content)
      const ids = [...new Set(page.content.map((item) => item.psychiatristId))]
      const loaded = await Promise.all(ids.map((id) => api<Psychiatrist>(`/api/psychiatrists/${id}`)))
      setDoctors(Object.fromEntries(loaded.map((item) => [item.id, item])))
      const proofEntries = await Promise.all(page.content.map(async (item) => {
        const list = await api<PaymentProof[]>(`/api/appointments/${item.id}/payments`, {}, token).catch(() => [])
        return [item.id, list] as const
      }))
      setProofs(Object.fromEntries(proofEntries))
      setSelected((current) => page.content.find((item) => item.id === current?.id)
        ?? page.content.find((item) => item.status === 'REQUIRES_RESCHEDULING')
        ?? page.content.find((item) => item.status !== 'CANCELLED')
        ?? page.content[0]
        ?? null)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load appointments')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [token])

  useEffect(() => {
    async function loadSlots() {
      if (!selected || selected.status !== 'REQUIRES_RESCHEDULING') {
        setSlots([])
        setNewSlot(null)
        return
      }
      const collected: Slot[] = []
      for (const date of nextDates(7)) {
        collected.push(...await api<Slot[]>(`/api/appointments/slots?psychiatristId=${selected.psychiatristId}&date=${date}`))
      }
      setSlots(collected.slice(0, 4))
    }
    void loadSlots()
  }, [selected])

  const counts = useMemo(() => ({
    confirmed: appointments.filter((item) => item.status === 'CONFIRMED').length,
    pending: appointments.filter((item) => item.status === 'PAYMENT_SUBMITTED' || item.status === 'PENDING_PAYMENT').length,
    reschedule: appointments.filter((item) => item.status === 'REQUIRES_RESCHEDULING').length,
  }), [appointments])

  const visible = appointments.filter((item) => {
    if (filter === 'upcoming') return item.status === 'CONFIRMED' || item.status === 'PAYMENT_VERIFIED'
    if (filter === 'reschedule') return item.status === 'REQUIRES_RESCHEDULING'
    if (filter === 'rejected') return item.status === 'PAYMENT_REJECTED'
    if (filter === 'past') return item.status === 'CANCELLED'
    return true
  })

  async function uploadReceipt(appointmentId: number, file: File) {
    if (!token) return
    try {
      const body = new FormData()
      body.append('file', file)
      await api(`/api/payments?appointmentId=${appointmentId}`, { method: 'POST', body }, token)
      await load()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to upload the receipt')
    }
  }

  async function confirmSlot() {
    if (!token || !selected || !newSlot) return
    try {
      await api(`/api/appointments/${selected.id}/reschedule`, {
        method: 'PATCH',
        body: JSON.stringify({ appointmentDate: newSlot.date, startTime: newSlot.startTime }),
      }, token)
      await load()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to confirm the new slot')
    }
  }

  async function openReceipt(appointmentId: number) {
    if (!token) return
    const list = proofs[appointmentId] || []
    if (!list[0]) return
    const blob = await apiBlob(`/api/payments/${list[0].id}/file`, token)
    window.open(URL.createObjectURL(blob), '_blank')
  }

  const doctor = selected ? doctors[selected.psychiatristId] : undefined
  const actionNeeded = appointments.find((item) => item.status === 'REQUIRES_RESCHEDULING')
  const confirmed = appointments.find((item) => item.status === 'CONFIRMED')
  const pending = appointments.find((item) => item.status === 'PAYMENT_SUBMITTED' || item.status === 'PENDING_PAYMENT')

  return (
    <AppShell plant>
      <section className="wrap portal-head">
        <div>
          <div className="kicker">Patient Portal · {user ? `${user.firstName} ${user.lastName}` : ''}</div>
          <h1>Your upcoming sessions, <em>all in one place.</em></h1>
        </div>
        <Link className="btn" to="/">+ Book New Session</Link>
      </section>
      <section className="stats">
        <div className="wrap" style={{ display: 'contents' }}>
          <div className="stat"><CalendarIcon /><div><strong>{counts.confirmed} Confirmed Session{counts.confirmed === 1 ? '' : 's'}</strong><p className="meta">{confirmed ? `${formatDate(confirmed.appointmentDate)} at ${formatRange(confirmed.startTime, confirmed.endTime)}` : 'Your verified upcoming visits will appear here.'}</p></div></div>
          <div className="stat"><HourglassIcon /><div><strong>{counts.pending} Pending Verification</strong><p className="meta">{pending ? 'Receipt uploaded; receptionist review in progress.' : 'No receipts are waiting for review.'}</p></div></div>
          <div className="stat"><BellIcon /><div><strong>{counts.reschedule} Reschedule Needed</strong><p className="meta">{actionNeeded ? 'A psychiatrist schedule change needs a new hour.' : 'No schedule changes need your attention.'}</p></div></div>
        </div>
      </section>
      <section className="wrap split">
        <div>
          {actionNeeded && (
            <div className="alert warning">
              <div>
                <strong>Action needed: schedule changed</strong>
                <p>Your {formatDate(actionNeeded.appointmentDate)} · {formatRange(actionNeeded.startTime, actionNeeded.endTime)} slot requires rescheduling. No extra payment is needed.</p>
              </div>
              <button className="btn" onClick={() => setSelected(actionNeeded)}>Choose New Slot</button>
            </div>
          )}
          <h2>Appointment Records</h2>
          <p className="lede">Select any session to inspect its receipt status, clinic notes, or reschedule options.</p>
          <div className="filters">
            {[
              ['all', `All (${appointments.length})`],
              ['upcoming', `Upcoming (${appointments.filter((item) => item.status === 'CONFIRMED' || item.status === 'PAYMENT_VERIFIED').length})`],
              ['reschedule', `Needs Reschedule (${counts.reschedule})`],
              ['rejected', `Receipt Rejected (${appointments.filter((item) => item.status === 'PAYMENT_REJECTED').length})`],
              ['past', `Past (${appointments.filter((item) => item.status === 'CANCELLED').length})`],
            ].map(([key, label]) => (
              <button key={key} className={`chip ${filter === key ? 'active' : ''}`} onClick={() => setFilter(key)}>{label}</button>
            ))}
          </div>
          {loading && <p className="loading">Loading appointment records…</p>}
          {error && <p className="error-text">{error}</p>}
          {!loading && visible.length === 0 && <p className="empty">No appointments in this view yet.</p>}
          {visible.map((item) => {
            const psychiatrist = doctors[item.psychiatristId]
            const receipt = proofs[item.id]?.[0]
            return (
              <article className={`record-row ${item.id === selected?.id ? 'selected' : ''}`} key={item.id}>
                <img className="avatar" src={portraitFor(item.psychiatristId)} alt="" />
                <div>
                  <div className="record-title">
                    <strong>{psychiatrist ? doctorName(psychiatrist.firstName, psychiatrist.lastName) : `Psychiatrist #${item.psychiatristId}`}</strong>
                    <span className={statusClass(item.status)}>{statusLabel(item.status)}</span>
                  </div>
                  <div>{formatDate(item.appointmentDate)} · {formatRange(item.startTime, item.endTime)} ({item.durationMinutes} min)</div>
                  <div className="meta">
                    {money(item.feeAmount, item.currency)}
                    {receipt ? ` · ${receipt.originalFilename}` : ''}
                    {item.bookingType === 'WALK_IN' ? ' · Walk-in visit' : ' · Online booking'}
                  </div>
                </div>
                <div className="stack">
                  <button className="linkish" onClick={() => setSelected(item)}>
                    {item.status === 'REQUIRES_RESCHEDULING' ? 'Pick New Hour' : item.status === 'PAYMENT_SUBMITTED' ? 'Check Status' : item.status === 'CANCELLED' ? 'View Summary' : 'View Details'}
                  </button>
                  {item.status === 'PAYMENT_REJECTED' || item.status === 'PENDING_PAYMENT' ? (
                    <label className="linkish">
                      Re-upload Receipt
                      <input hidden type="file" accept="image/png,image/jpeg,application/pdf" onChange={(e) => e.target.files?.[0] && void uploadReceipt(item.id, e.target.files[0])} />
                    </label>
                  ) : receipt ? (
                    <button className="linkish" onClick={() => void openReceipt(item.id)}>View Receipt</button>
                  ) : null}
                </div>
              </article>
            )
          })}
        </div>
        <aside className="rail">
          <div className="rail-head">
            <h3>Session Details</h3>
            {selected && <span className={statusClass(selected.status)}>{statusLabel(selected.status)}</span>}
          </div>
          {!selected && <p className="empty">Select an appointment to inspect it.</p>}
          {selected && (
            <>
              <div className="doctor-row" style={{ gridTemplateColumns: '56px 1fr', border: 0, paddingTop: 0 }}>
                <img className="avatar" src={portraitFor(selected.psychiatristId)} alt="" />
                <div>
                  <strong>{doctor ? doctorName(doctor.firstName, doctor.lastName) : `Psychiatrist #${selected.psychiatristId}`}</strong>
                  <div className="meta">{doctor ? specialtyLine(doctor.specializations.map((item) => item.name)) : ''}</div>
                </div>
              </div>
              <p className="kicker">Scheduled time</p>
              <p>{formatDate(selected.appointmentDate)} · {formatRange(selected.startTime, selected.endTime)}</p>
              <p className="kicker" style={{ marginTop: 12 }}>Payment status</p>
              <p>{statusLabel(selected.status)} · {money(selected.feeAmount, selected.currency)}</p>
              {selected.reason && <p className="meta" style={{ marginTop: 8 }}>{selected.reason}</p>}
              {selected.status === 'REQUIRES_RESCHEDULING' && (
                <>
                  <p style={{ marginTop: 12 }}>Select one of the open replacement slots below. Payment already verified is carried forward.</p>
                  <p className="kicker" style={{ marginTop: 12 }}>Available replacement slots</p>
                  <div className="stack" style={{ marginTop: 8 }}>
                    {slots.length === 0 && <p className="empty">No replacement slots are open yet.</p>}
                    {slots.map((slot) => (
                      <button key={`${slot.date}-${slot.startTime}`} className={`slot ${newSlot?.startTime === slot.startTime && newSlot.date === slot.date ? 'active' : ''}`} onClick={() => setNewSlot(slot)}>
                        {formatDate(slot.date)} · {formatRange(slot.startTime, slot.endTime)}
                      </button>
                    ))}
                  </div>
                  <button className="btn-green full" style={{ marginTop: 12 }} onClick={() => void confirmSlot()} disabled={!newSlot}>Confirm New 1-Hour Slot</button>
                </>
              )}
            </>
          )}
        </aside>
      </section>
    </AppShell>
  )
}
