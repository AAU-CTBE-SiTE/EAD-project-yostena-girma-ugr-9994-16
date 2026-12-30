import { FormEvent, useEffect, useMemo, useState } from 'react'
import { api, apiBlob, ApiError, type Appointment, type Page, type PaymentProof, type Psychiatrist, type Slot, type User } from '../api'
import { useAuth } from '../auth'
import { BellIcon, CalendarIcon, HourglassIcon, PersonIcon } from '../components/Icons'
import { AppShell, Modal } from '../components/Layout'
import { doctorName, formatDate, formatRange, fullName, isoDate, money, nextDates, specialtyLine, statusClass, statusLabel } from '../format'

export function ReceptionPage() {
  const { token, user } = useAuth()
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [payments, setPayments] = useState<PaymentProof[]>([])
  const [doctors, setDoctors] = useState<Record<number, Psychiatrist>>({})
  const [patients, setPatients] = useState<Record<number, User>>({})
  const [filter, setFilter] = useState('all')
  const [doctorFilter, setDoctorFilter] = useState('all')
  const [selected, setSelected] = useState<Appointment | null>(null)
  const [receiptUrl, setReceiptUrl] = useState('')
  const [error, setError] = useState('')
  const [walkInOpen, setWalkInOpen] = useState(false)
  const [rescheduleOpen, setRescheduleOpen] = useState(false)
  const [loading, setLoading] = useState(true)

  async function load() {
    if (!token) return
    setLoading(true)
    try {
      const [appointmentPage, paymentPage, doctorPage] = await Promise.all([
        api<Page<Appointment>>('/api/appointments?page=0&size=50', {}, token),
        api<Page<PaymentProof>>('/api/payments?page=0&size=50', {}, token),
        api<Page<Psychiatrist>>('/api/psychiatrists?page=0&size=50'),
      ])
      setAppointments(appointmentPage.content)
      setPayments(paymentPage.content)
      setDoctors(Object.fromEntries(doctorPage.content.map((item) => [item.id, item])))
      const ids = [...new Set(appointmentPage.content.map((item) => item.patientId))]
      const loaded = await Promise.all(ids.map((id) => api<User>(`/api/users/${id}`, {}, token).catch(() => null)))
      setPatients(Object.fromEntries(loaded.filter(Boolean).map((item) => [item!.id, item!])))
      setSelected((current) => appointmentPage.content.find((item) => item.id === current?.id)
        ?? appointmentPage.content.find((item) => item.status === 'PAYMENT_SUBMITTED')
        ?? appointmentPage.content.find((item) => item.status === 'PENDING_PAYMENT')
        ?? appointmentPage.content.find((item) => item.status !== 'CANCELLED')
        ?? appointmentPage.content[0]
        ?? null)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load the receptionist desk')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [token])

  useEffect(() => {
    let objectUrl = ''
    async function loadReceipt() {
      if (!token || !selected) return
      const proof = payments.find((item) => item.appointmentId === selected.id)
      if (!proof) {
        setReceiptUrl('')
        return
      }
      try {
        const blob = await apiBlob(`/api/payments/${proof.id}/file`, token)
        objectUrl = URL.createObjectURL(blob)
        setReceiptUrl(objectUrl)
      } catch {
        setReceiptUrl('')
      }
    }
    void loadReceipt()
    return () => { if (objectUrl) URL.revokeObjectURL(objectUrl) }
  }, [selected, payments, token])

  const visible = appointments.filter((item) => {
    if (doctorFilter !== 'all' && String(item.psychiatristId) !== doctorFilter) return false
    if (filter === 'pending') return item.status === 'PAYMENT_SUBMITTED' || item.status === 'PENDING_PAYMENT'
    if (filter === 'reschedule') return item.status === 'REQUIRES_RESCHEDULING'
    if (filter === 'confirmed') return item.status === 'CONFIRMED'
    return true
  })

  const selectedProof = selected ? payments.find((item) => item.appointmentId === selected.id) : undefined
  const alertItem = appointments.find((item) => item.status === 'REQUIRES_RESCHEDULING')
  const today = isoDate(new Date())
  const counts = useMemo(() => ({
    pending: appointments.filter((item) => item.status === 'PAYMENT_SUBMITTED').length,
    alerts: appointments.filter((item) => item.status === 'REQUIRES_RESCHEDULING').length,
    confirmedToday: appointments.filter((item) => item.status === 'CONFIRMED' && item.appointmentDate === today).length,
  }), [appointments, today])

  async function cancelSelected() {
    if (!token || !selected) return
    try {
      await api(`/api/appointments/${selected.id}/cancel`, {
        method: 'PATCH',
        body: JSON.stringify({ reason: 'Cancelled by reception' }),
      }, token)
      await load()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to cancel this appointment')
    }
  }

  async function review(action: 'verify' | 'reject') {
    if (!token || !selected) return
    const proof = payments.find((item) => item.appointmentId === selected.id && item.status === 'SUBMITTED')
    if (!proof) {
      setError('This appointment has no submitted receipt to review.')
      return
    }
    try {
      await api(`/api/payments/${proof.id}/${action}`, {
        method: 'PATCH',
        body: JSON.stringify({ note: action === 'verify' ? 'Payment received' : 'Receipt rejected' }),
      }, token)
      if (action === 'verify') {
        await api(`/api/appointments/${selected.id}/confirm`, { method: 'PATCH' }, token)
      }
      await load()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to review this receipt')
    }
  }

  function patientLabel(id: number) {
    return patients[id] ? fullName(patients[id].firstName, patients[id].lastName) : `Patient #${id}`
  }

  function doctorLabel(id: number) {
    return doctors[id] ? doctorName(doctors[id].firstName, doctors[id].lastName) : `Psychiatrist #${id}`
  }

  return (
    <AppShell plant>
      <section className="wrap portal-head">
        <div>
          <div className="kicker">Receptionist Desk · {user ? fullName(user.firstName, user.lastName) : ''}</div>
          <h1>Verify payments, <em>confirm visits & walk-ins.</em></h1>
        </div>
        <button className="btn" onClick={() => setWalkInOpen(true)}><PersonIcon /> Register Walk-In</button>
      </section>
      <section className="stats">
        <div className="stat"><HourglassIcon /><div><strong>{counts.pending} Pending Payments</strong><p className="meta">Transfer screenshots waiting for approval.</p></div></div>
        <div className="stat"><BellIcon /><div><strong>{counts.alerts} Schedule Alert</strong><p className="meta">Appointments affected by availability updates.</p></div></div>
        <div className="stat"><CalendarIcon /><div><strong>{counts.confirmedToday} Confirmed Today</strong><p className="meta">All 1-hour clinic consultations.</p></div></div>
      </section>
      <section className="wrap split">
        <div>
          {alertItem && (
            <div className="alert warning">
              <div>
                <strong>Schedule change: {doctorLabel(alertItem.psychiatristId)}</strong>
                <p>{patientLabel(alertItem.patientId)} needs rescheduling from {formatDate(alertItem.appointmentDate)} · {formatRange(alertItem.startTime, alertItem.endTime)}.</p>
              </div>
              <button className="btn" onClick={() => { setFilter('reschedule'); setSelected(alertItem) }}>Show Affected</button>
            </div>
          )}
          {error && <p className="error-text">{error}</p>}
          <div className="queue-tools">
            <div>
              <h2>Appointment Queue</h2>
              <p className="lede">Click any patient row to inspect their payment receipt or manage their slot.</p>
            </div>
            <select className="search-select" value={doctorFilter} onChange={(e) => setDoctorFilter(e.target.value)}>
              <option value="all">All Psychiatrists</option>
              {Object.values(doctors).map((doctor) => (
                <option key={doctor.id} value={doctor.id}>{doctorName(doctor.firstName, doctor.lastName)}</option>
              ))}
            </select>
          </div>
          <div className="filters">
            {[
              ['all', `All Records (${appointments.length})`],
              ['pending', `Pending Payment (${appointments.filter((item) => item.status === 'PAYMENT_SUBMITTED' || item.status === 'PENDING_PAYMENT').length})`],
              ['reschedule', `Needs Reschedule (${counts.alerts})`],
              ['confirmed', `Confirmed (${appointments.filter((item) => item.status === 'CONFIRMED').length})`],
            ].map(([key, label]) => (
              <button key={key} className={`chip ${filter === key ? 'active' : ''}`} onClick={() => setFilter(key)}>{label}</button>
            ))}
          </div>
          {loading && <p className="loading">Loading the appointment queue…</p>}
          {!loading && visible.length === 0 && <p className="empty">No appointments match this filter.</p>}
          {visible.map((item) => {
            const proof = payments.find((payment) => payment.appointmentId === item.id)
            return (
              <article className="record-row plain" key={item.id}>
                <div>
                  <div className="record-title">
                    <strong>{patientLabel(item.patientId)}{item.bookingType === 'WALK_IN' ? ' (Walk-In)' : ''}</strong>
                    <span className={statusClass(item.status)}>{statusLabel(item.status)}</span>
                  </div>
                  <div className="meta">{doctorLabel(item.psychiatristId)} · {formatDate(item.appointmentDate)} · {formatRange(item.startTime, item.endTime)}</div>
                  <div className="tiny">
                    {proof ? `Receipt: ${proof.originalFilename}` : item.bookingType === 'WALK_IN' ? 'Paid at reception desk' : 'No receipt uploaded yet'}
                    {` · ${money(item.feeAmount, item.currency)}`}
                  </div>
                </div>
                <button className="linkish" onClick={() => setSelected(item)}>
                  {item.status === 'PAYMENT_SUBMITTED' ? 'Review Receipt' : item.status === 'REQUIRES_RESCHEDULING' ? 'Reschedule' : 'View Record'}
                </button>
              </article>
            )
          })}
        </div>
        <aside className="rail">
          <div className="rail-head">
            <h3>Payment Review</h3>
            {selected && <span className={statusClass(selected.status)}>{statusLabel(selected.status)}</span>}
          </div>
          {!selected && <p className="empty">Select a queue row to review payment.</p>}
          {selected && (
            <>
              <div className="soft-panel">
                <strong>{patientLabel(selected.patientId)}</strong>
                <div className="meta">{patients[selected.patientId]?.phoneNumber || patients[selected.patientId]?.email}</div>
                <div>{doctorLabel(selected.psychiatristId)}</div>
                <div className="meta">{doctors[selected.psychiatristId] ? specialtyLine(doctors[selected.psychiatristId].specializations.map((item) => item.name)) : ''}</div>
                <div>{formatDate(selected.appointmentDate)} · {formatRange(selected.startTime, selected.endTime)}</div>
              </div>
              <p className="kicker" style={{ marginTop: 14 }}>Uploaded receipt</p>
              <p className="tiny">{selectedProof ? `${selectedProof.originalFilename} · ${money(selected.feeAmount, selected.currency)}` : 'No receipt uploaded yet.'}</p>
              {receiptUrl ? <img className="receipt-preview" src={receiptUrl} alt="Uploaded receipt" /> : <div className="receipt-preview" />}
              <div className="stack" style={{ marginTop: 12 }}>
                <button className="btn-green" onClick={() => void review('verify')} disabled={selected.status !== 'PAYMENT_SUBMITTED'}>Verify & Confirm</button>
                <button className="btn-outline" onClick={() => setRescheduleOpen(true)}>Reschedule</button>
                <button className="btn-danger" onClick={() => void review('reject')} disabled={selected.status !== 'PAYMENT_SUBMITTED'}>Reject</button>
                <button className="btn-outline" onClick={() => void cancelSelected()} disabled={selected.status === 'CANCELLED'}>Cancel appointment</button>
              </div>
            </>
          )}
        </aside>
      </section>
      {walkInOpen && token && (
        <WalkInModal token={token} doctors={Object.values(doctors)} onClose={() => setWalkInOpen(false)} onSaved={() => { setWalkInOpen(false); void load() }} />
      )}
      {rescheduleOpen && token && selected && (
        <RescheduleModal
          token={token}
          appointment={selected}
          onClose={() => setRescheduleOpen(false)}
          onSaved={() => { setRescheduleOpen(false); void load() }}
        />
      )}
    </AppShell>
  )
}

function WalkInModal({ token, doctors, onClose, onSaved }: { token: string; doctors: Psychiatrist[]; onClose: () => void; onSaved: () => void }) {
  const [mode, setMode] = useState<'find' | 'register'>('find')
  const [email, setEmail] = useState('')
  const [patients, setPatients] = useState<User[]>([])
  const [patientId, setPatientId] = useState('')
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [phoneNumber, setPhoneNumber] = useState('')
  const [password, setPassword] = useState('Password1')
  const [psychiatristId, setPsychiatristId] = useState(doctors[0]?.id ?? 0)
  const [date, setDate] = useState(isoDate(new Date()))
  const [slots, setSlots] = useState<Slot[]>([])
  const [startTime, setStartTime] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (mode !== 'find') return
    api<Page<User>>(`/api/users?role=PATIENT&page=0&size=50${email ? `&email=${encodeURIComponent(email)}` : ''}`, {}, token)
      .then((page) => {
        setPatients(page.content)
        setPatientId((current) => page.content.some((item) => String(item.id) === current) ? current : String(page.content[0]?.id ?? ''))
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Unable to load patients'))
  }, [email, mode, token])

  useEffect(() => {
    if (!psychiatristId) return
    api<Slot[]>(`/api/appointments/slots?psychiatristId=${psychiatristId}&date=${date}`)
      .then((items) => {
        setSlots(items)
        setStartTime(items[0]?.startTime ?? '')
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Unable to load slots'))
  }, [psychiatristId, date])

  async function save(event: FormEvent) {
    event.preventDefault()
    try {
      let selectedPatientId = Number(patientId)
      if (mode === 'register') {
        const created = await api<User>('/api/auth/register', {
          method: 'POST',
          body: JSON.stringify({ firstName, lastName, email, password, phoneNumber }),
        })
        selectedPatientId = created.id
      }
      await api('/api/appointments/walk-in', {
        method: 'POST',
        body: JSON.stringify({ patientId: selectedPatientId, psychiatristId, appointmentDate: date, startTime }),
      }, token)
      onSaved()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to create walk-in appointment')
    }
  }

  return (
    <Modal onClose={onClose}>
      <form onSubmit={save}>
        <h2>Register Walk-In</h2>
        <div className="tabs">
          <button type="button" className={mode === 'find' ? 'active' : ''} onClick={() => setMode('find')}>Find patient</button>
          <button type="button" className={mode === 'register' ? 'active' : ''} onClick={() => setMode('register')}>Register patient</button>
        </div>
        {mode === 'find' ? (
          <>
            <label className="field">Search by email<input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="hana@mindcare.local" /></label>
            <label className="field">Patient
              <select value={patientId} onChange={(e) => setPatientId(e.target.value)} required>
                {patients.length === 0 && <option value="">No matching patients</option>}
                {patients.map((patient) => (
                  <option key={patient.id} value={patient.id}>{fullName(patient.firstName, patient.lastName)} · {patient.email}</option>
                ))}
              </select>
            </label>
          </>
        ) : (
          <>
            <label className="field">First name<input value={firstName} onChange={(e) => setFirstName(e.target.value)} required /></label>
            <label className="field">Last name<input value={lastName} onChange={(e) => setLastName(e.target.value)} required /></label>
            <label className="field">Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required /></label>
            <label className="field">Phone number<input value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} /></label>
            <label className="field">Temporary password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required minLength={8} /></label>
          </>
        )}
        <label className="field">Psychiatrist
          <select value={psychiatristId} onChange={(e) => setPsychiatristId(Number(e.target.value))}>
            {doctors.map((doctor) => <option key={doctor.id} value={doctor.id}>{doctorName(doctor.firstName, doctor.lastName)}</option>)}
          </select>
        </label>
        <label className="field">Date<input type="date" value={date} onChange={(e) => setDate(e.target.value)} /></label>
        <label className="field">Slot
          <select value={startTime} onChange={(e) => setStartTime(e.target.value)} required>
            {slots.map((slot) => <option key={slot.startTime} value={slot.startTime}>{formatRange(slot.startTime, slot.endTime)}</option>)}
          </select>
        </label>
        {error && <p className="error-text">{error}</p>}
        <div className="row-actions">
          <button className="btn">Save Walk-In</button>
          <button type="button" className="btn-outline" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  )
}

function RescheduleModal({ token, appointment, onClose, onSaved }: { token: string; appointment: Appointment; onClose: () => void; onSaved: () => void }) {
  const [slots, setSlots] = useState<Slot[]>([])
  const [choice, setChoice] = useState<Slot | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    async function load() {
      const collected: Slot[] = []
      for (const date of nextDates(7)) {
        collected.push(...await api<Slot[]>(`/api/appointments/slots?psychiatristId=${appointment.psychiatristId}&date=${date}`))
      }
      setSlots(collected.slice(0, 6))
    }
    void load()
  }, [appointment.psychiatristId])

  async function save() {
    if (!choice) return
    try {
      await api(`/api/appointments/${appointment.id}/reschedule`, {
        method: 'PATCH',
        body: JSON.stringify({ appointmentDate: choice.date, startTime: choice.startTime }),
      }, token)
      onSaved()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to reschedule this appointment')
    }
  }

  return (
    <Modal onClose={onClose}>
      <h2>Reschedule visit</h2>
      <p className="lede">Choose an open one-hour slot for this patient.</p>
      <div className="stack" style={{ margin: '16px 0' }}>
        {slots.map((slot) => (
          <button key={`${slot.date}-${slot.startTime}`} className={`slot ${choice?.date === slot.date && choice.startTime === slot.startTime ? 'active' : ''}`} onClick={() => setChoice(slot)}>
            {formatDate(slot.date)} · {formatRange(slot.startTime, slot.endTime)}
          </button>
        ))}
        {slots.length === 0 && <p className="empty">No open slots in the next few days.</p>}
      </div>
      {error && <p className="error-text">{error}</p>}
      <div className="row-actions">
        <button className="btn" onClick={() => void save()} disabled={!choice}>Confirm New Slot</button>
        <button type="button" className="btn-outline" onClick={onClose}>Cancel</button>
      </div>
    </Modal>
  )
}
