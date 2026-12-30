import { FormEvent, useEffect, useMemo, useState } from 'react'
import { api, ApiError, type Appointment, type ClinicInfo, type Fee, type Page, type Psychiatrist, type Role, type User } from '../api'
import { useAuth } from '../auth'
import { CalendarIcon, CheckIcon, HourglassIcon, PersonIcon, SendIcon, SparkIcon } from '../components/Icons'
import { AppShell, Modal } from '../components/Layout'
import { doctorName, fullName, money, monthLabel, portraitFor, specialtyLine } from '../format'

export function AdminPage() {
  const { token } = useAuth()
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [doctors, setDoctors] = useState<Psychiatrist[]>([])
  const [users, setUsers] = useState<User[]>([])
  const [fee, setFee] = useState<Fee | null>(null)
  const [clinic, setClinic] = useState<ClinicInfo | null>(null)
  const [question, setQuestion] = useState('How many appointments are waiting for payment verification?')
  const [answer, setAnswer] = useState('')
  const [error, setError] = useState('')
  const [creating, setCreating] = useState(false)
  const [editingFee, setEditingFee] = useState(false)
  const [editingClinic, setEditingClinic] = useState(false)
  const [loading, setLoading] = useState(true)

  async function load() {
    if (!token) return
    setLoading(true)
    try {
      const [appointmentPage, doctorPage, userPage, currentFee, clinicInfo] = await Promise.all([
        api<Page<Appointment>>('/api/appointments?page=0&size=100', {}, token),
        api<Page<Psychiatrist>>('/api/psychiatrists?page=0&size=50', {}, token),
        api<Page<User>>('/api/users?page=0&size=50', {}, token),
        api<Fee>('/api/clinic/fees/current'),
        api<ClinicInfo>('/api/clinic'),
      ])
      setAppointments(appointmentPage.content)
      setDoctors(doctorPage.content)
      setUsers(userPage.content)
      setFee(currentFee)
      setClinic(clinicInfo)
      const waiting = appointmentPage.content.filter((item) => item.status === 'PAYMENT_SUBMITTED')
      setAnswer(`There are currently ${waiting.length} appointments waiting for payment verification.`)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load clinic operations')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [token])

  const stats = useMemo(() => ({
    total: appointments.length,
    confirmed: appointments.filter((item) => item.status === 'CONFIRMED').length,
    pending: appointments.filter((item) => item.status === 'PAYMENT_SUBMITTED').length,
    rescheduled: appointments.filter((item) => item.status === 'REQUIRES_RESCHEDULING').length,
    cancelled: appointments.filter((item) => item.status === 'CANCELLED').length,
  }), [appointments])

  function ask(text: string) {
    setQuestion(text)
    const waiting = appointments.filter((item) => item.status === 'PAYMENT_SUBMITTED')
    const monthAppointments = appointments.filter((item) => item.appointmentDate.startsWith(new Date().toISOString().slice(0, 7)))
    const ranked = [...doctors]
      .map((doctor) => ({ doctor, count: appointments.filter((item) => item.psychiatristId === doctor.id).length }))
      .sort((a, b) => b.count - a.count)
    const inactive = users.filter((item) => !item.active)
    const lower = text.toLowerCase()
    if (lower.includes('payment') || lower.includes('verif')) {
      const byDoctor = waiting.reduce<Record<number, number>>((map, item) => {
        map[item.psychiatristId] = (map[item.psychiatristId] || 0) + 1
        return map
      }, {})
      const detail = Object.entries(byDoctor)
        .map(([id, count]) => {
          const doctor = doctors.find((item) => item.id === Number(id))
          return `${count} for ${doctor ? doctorName(doctor.firstName, doctor.lastName) : `psychiatrist #${id}`}`
        })
        .join(' and ')
      setAnswer(`There are currently ${waiting.length} appointments waiting for payment verification${detail ? `, including ${detail}` : ''}.`)
      return
    }
    if (lower.includes('month') || lower.includes('booked')) {
      setAnswer(`${monthAppointments.length} appointments are booked for ${monthLabel()}.`)
      return
    }
    if (lower.includes('top') || lower.includes('most')) {
      const top = ranked[0]
      setAnswer(top ? `${doctorName(top.doctor.firstName, top.doctor.lastName)} currently has the most appointments (${top.count}).` : 'No psychiatrist appointment counts are available yet.')
      return
    }
    if (lower.includes('unavailable') || lower.includes('staff')) {
      setAnswer(inactive.length ? `${inactive.map((item) => fullName(item.firstName, item.lastName)).join(', ')} ${inactive.length === 1 ? 'is' : 'are'} inactive.` : 'All listed staff accounts are currently active.')
      return
    }
    setAnswer('Ask about payment verification, bookings this month, the busiest psychiatrist, or unavailable staff. The dedicated AI Service is not connected yet, so answers currently use live clinic records.')
  }

  return (
    <AppShell plant>
      <section className="wrap portal-head">
        <div>
          <div className="kicker">Administrator Console · Clinic Operations</div>
          <h1>Clinic activity, <em>staff & AI insights.</em></h1>
        </div>
        <div className="row-actions">
          <span className="month-pill">{monthLabel()} (This Month)</span>
          <button className="btn" onClick={() => setCreating(true)}><PersonIcon /> Create Staff Account</button>
        </div>
      </section>
      <section className="stats">
        <div className="stat"><CalendarIcon /><div><strong>{stats.total} Total Appointments</strong><p className="meta">{monthLabel()} · 1-hour clinic consultations.</p></div></div>
        <div className="stat"><CheckIcon /><div><strong>{stats.confirmed} Confirmed</strong><p className="meta">Verified payments and finished sessions.</p></div></div>
        <div className="stat"><HourglassIcon /><div><strong>{stats.pending} Pending · {stats.rescheduled} Rescheduled · {stats.cancelled} Cancelled</strong><p className="meta">Requires receptionist or patient follow-up.</p></div></div>
      </section>
      <section className="wrap split">
        <div>
          {error && <p className="error-text">{error}</p>}
          {loading && <p className="loading">Loading clinic operations…</p>}
          <h2>Psychiatrist Activity & Availability</h2>
          <p className="lede">Individual appointment counts and reported availability for the selected period.</p>
          {doctors.map((doctor) => {
            const mine = appointments.filter((item) => item.psychiatristId === doctor.id)
            const confirmed = mine.filter((item) => item.status === 'CONFIRMED').length
            const pending = mine.filter((item) => item.status === 'PAYMENT_SUBMITTED').length
            return (
              <article className="record-row" key={doctor.id}>
                <img className="avatar" src={portraitFor(doctor.id)} alt="" />
                <div>
                  <strong>{doctorName(doctor.firstName, doctor.lastName)}</strong>
                  <div className="meta">{specialtyLine(doctor.specializations.map((item) => item.name))}</div>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <strong>{mine.length} appointments</strong>
                  <div className="tiny">{confirmed} confirmed · {pending} pending</div>
                  <div className={doctor.active ? 'badge success' : 'badge warning'}>{doctor.active ? 'Available' : 'Unavailable'}</div>
                </div>
              </article>
            )
          })}
          <div className="queue-tools" style={{ marginTop: 32 }}>
            <div>
              <h2>Clinic Information</h2>
              <p className="lede">{clinic ? `${clinic.name} · ${clinic.address}, ${clinic.city}` : 'Loading clinic details…'}</p>
            </div>
            <button className="btn-outline" onClick={() => setEditingClinic(true)}>Edit clinic information</button>
          </div>
          <div className="queue-tools" style={{ marginTop: 32 }}>
            <div>
              <h2>User Accounts & Clinic Fee</h2>
              <p className="lede">Assign roles, activate or deactivate accounts, and set the standard 1-hour fee.</p>
            </div>
            <div className="fee-pill">
              <div>
                <div className="tiny">1-Hr Fee</div>
                <strong>{fee ? money(fee.amount, fee.currency) : '—'}</strong>
              </div>
              <button className="linkish" onClick={() => setEditingFee(true)}>Edit</button>
            </div>
          </div>
          {users.map((staff) => (
            <article className="staff-row" key={staff.id}>
              <div>
                <strong>{fullName(staff.firstName, staff.lastName)}</strong>
                <div className="meta">{staff.roles.join(' · ') || 'PATIENT'}</div>
              </div>
              <div className="row-actions">
                <select
                  value={primaryRole(staff.roles)}
                  onChange={(event) => token && api(`/api/users/${staff.id}/roles`, { method: 'PUT', body: JSON.stringify({ roles: [event.target.value] }) }, token).then(() => load()).catch((err) => setError(err instanceof ApiError ? err.message : 'Unable to update roles'))}
                >
                  {(['PATIENT', 'RECEPTIONIST', 'PSYCHIATRIST', 'ADMINISTRATOR'] as Role[]).map((role) => (
                    <option key={role} value={role}>{role}</option>
                  ))}
                </select>
                <span className={staff.active ? 'badge success' : 'badge'}>{staff.active ? 'Active' : 'Inactive'}</span>
                <button className="btn-outline" onClick={() => token && api(`/api/users/${staff.id}/status`, { method: 'PATCH', body: JSON.stringify({ active: !staff.active }) }, token).then(() => load()).catch((err) => setError(err instanceof ApiError ? err.message : 'Unable to update staff status'))}>
                  {staff.active ? 'Deactivate' : 'Activate'}
                </button>
              </div>
            </article>
          ))}
        </div>
        <aside className="rail">
          <div className="rail-head">
            <h3><SparkIcon /> AI Assistant</h3>
            <span className="badge success">Clinic Data</span>
          </div>
          <p className="lede">Ask operational questions about bookings, payment queues, and psychiatrist availability.</p>
          <div className="ai-box">
            <div className="ai-label">MindCare AI</div>
            {answer || 'Loading clinic records…'}
          </div>
          <div className="kicker">Quick questions</div>
          <div className="quick" style={{ marginTop: 8 }}>
            <button className="chip" onClick={() => ask('How many appointments were booked this month?')}>Booked this month?</button>
            <button className="chip" onClick={() => ask('Which psychiatrist has the most appointments?')}>Top psychiatrist?</button>
            <button className="chip" onClick={() => ask('Which staff are unavailable?')}>Unavailable staff?</button>
          </div>
          <div className="ask-row">
            <input value={question} onChange={(e) => setQuestion(e.target.value)} placeholder="Ask about clinic activity…" />
            <button className="btn" onClick={() => ask(question)} aria-label="Ask"><SendIcon /></button>
          </div>
          <p className="tiny" style={{ marginTop: 10 }}>For administrative & statistical reporting only — not for patient diagnosis.</p>
        </aside>
      </section>
      {creating && token && <CreateStaffModal token={token} onClose={() => setCreating(false)} onSaved={() => { setCreating(false); void load() }} />}
      {editingFee && token && <FeeModal token={token} current={fee} onClose={() => setEditingFee(false)} onSaved={() => { setEditingFee(false); void load() }} />}
      {editingClinic && token && clinic && <ClinicModal token={token} current={clinic} onClose={() => setEditingClinic(false)} onSaved={() => { setEditingClinic(false); void load() }} />}
    </AppShell>
  )
}

function primaryRole(roles: Role[]): Role {
  return (['ADMINISTRATOR', 'PSYCHIATRIST', 'RECEPTIONIST', 'PATIENT'] as Role[]).find((role) => roles.includes(role)) ?? 'PATIENT'
}

function CreateStaffModal({ token, onClose, onSaved }: { token: string; onClose: () => void; onSaved: () => void }) {
  const [error, setError] = useState('')
  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await api('/api/users', {
        method: 'POST',
        body: JSON.stringify({
          firstName: form.get('firstName'),
          lastName: form.get('lastName'),
          email: form.get('email'),
          password: form.get('password'),
          role: form.get('role'),
        }),
      }, token)
      onSaved()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to create staff account')
    }
  }
  return (
    <Modal onClose={onClose}>
      <form onSubmit={save}>
        <h2>Create Staff Account</h2>
        <label className="field">First name<input name="firstName" required /></label>
        <label className="field">Last name<input name="lastName" required /></label>
        <label className="field">Email<input name="email" type="email" required /></label>
        <label className="field">Password<input name="password" type="password" required minLength={8} /></label>
        <label className="field">Role
          <select name="role" defaultValue="RECEPTIONIST">
            <option value="RECEPTIONIST">Receptionist</option>
            <option value="PSYCHIATRIST">Psychiatrist</option>
            <option value="ADMINISTRATOR">Administrator</option>
          </select>
        </label>
        {error && <p className="error-text">{error}</p>}
        <div className="row-actions">
          <button className="btn">Create</button>
          <button type="button" className="btn-outline" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  )
}

function ClinicModal({ token, current, onClose, onSaved }: { token: string; current: ClinicInfo; onClose: () => void; onSaved: () => void }) {
  const [form, setForm] = useState(current)
  const [error, setError] = useState('')
  async function save(event: FormEvent) {
    event.preventDefault()
    try {
      await api('/api/clinic', {
        method: 'PUT',
        body: JSON.stringify(form),
      }, token)
      onSaved()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to update clinic information')
    }
  }
  return (
    <Modal onClose={onClose}>
      <form onSubmit={save}>
        <h2>Edit clinic information</h2>
        <label className="field">Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
        <label className="field">Description<textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} required /></label>
        <label className="field">Address<input value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} required /></label>
        <label className="field">City<input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} required /></label>
        <label className="field">Phone<input value={form.phoneNumber} onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })} required /></label>
        <label className="field">Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></label>
        <label className="field">Opening hours<input value={form.openingHours} onChange={(e) => setForm({ ...form, openingHours: e.target.value })} required /></label>
        {error && <p className="error-text">{error}</p>}
        <div className="row-actions">
          <button className="btn">Save clinic information</button>
          <button type="button" className="btn-outline" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  )
}

function FeeModal({ token, current, onClose, onSaved }: { token: string; current: Fee | null; onClose: () => void; onSaved: () => void }) {
  const [amount, setAmount] = useState(String(current?.amount ?? 1500))
  const [error, setError] = useState('')
  async function save(event: FormEvent) {
    event.preventDefault()
    try {
      await api('/api/clinic/fees', {
        method: 'POST',
        body: JSON.stringify({ amount: Number(amount), currency: current?.currency || 'ETB' }),
      }, token)
      onSaved()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to update the clinic fee')
    }
  }
  return (
    <Modal onClose={onClose}>
      <form onSubmit={save}>
        <h2>Edit 1-hour fee</h2>
        <label className="field">Amount (ETB)<input value={amount} onChange={(e) => setAmount(e.target.value)} required /></label>
        {error && <p className="error-text">{error}</p>}
        <div className="row-actions">
          <button className="btn">Save fee</button>
          <button type="button" className="btn-outline" onClick={onClose}>Cancel</button>
        </div>
      </form>
    </Modal>
  )
}
