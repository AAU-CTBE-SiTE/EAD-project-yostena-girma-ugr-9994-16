import { useEffect, useMemo, useState } from 'react'
import { api, ApiError, type Appointment, type Availability, type Page, type Psychiatrist, type Slot, type User } from '../api'
import { useAuth } from '../auth'
import { BellIcon, CalendarIcon, ClockIcon } from '../components/Icons'
import { AppShell } from '../components/Layout'
import {
  CLINIC_HOURS,
  addHour,
  doctorName,
  formatDate,
  formatRange,
  fullName,
  isoDate,
  nextDates,
  normalizeTime,
  portraitFor,
  statusClass,
  statusLabel,
} from '../format'

type HourState = 'open' | 'booked' | 'unavailable'

export function PsychiatristPage() {
  const { token, user } = useAuth()
  const [profile, setProfile] = useState<Psychiatrist | null>(null)
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [patients, setPatients] = useState<Record<number, User>>({})
  const [date, setDate] = useState(isoDate(new Date()))
  const [availability, setAvailability] = useState<Availability[]>([])
  const [openSlots, setOpenSlots] = useState<Slot[]>([])
  const [pending, setPending] = useState<Record<string, HourState>>({})
  const [filter, setFilter] = useState('all')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  async function load() {
    if (!token) return
    setLoading(true)
    try {
      const page = await api<Page<Appointment>>('/api/appointments?page=0&size=50', {}, token)
      setAppointments(page.content)
      const ids = [...new Set(page.content.map((item) => item.patientId))]
      const loaded = await Promise.all(ids.map((id) => api<User>(`/api/users/${id}`, {}, token).catch(() => null)))
      setPatients(Object.fromEntries(loaded.filter(Boolean).map((item) => [item!.id, item!])))
      const doctors = await api<Page<Psychiatrist>>('/api/psychiatrists?page=0&size=50')
      const mine = doctors.content.find((item) => item.userId === user?.id) ?? null
      setProfile(mine)
      if (mine) {
        setAvailability(await api<Availability[]>(`/api/availability?psychiatristId=${mine.id}&from=${date}&to=${date}`))
        setOpenSlots(await api<Slot[]>(`/api/availability/slots?psychiatristId=${mine.id}&date=${date}`))
      }
      setPending({})
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to load the psychiatrist schedule')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [token, date])

  const today = isoDate(new Date())
  const visible = appointments.filter((item) => {
    if (filter === 'today') return item.appointmentDate === today
    if (filter === 'upcoming') return item.appointmentDate > today
    if (filter === 'updates') return item.status === 'REQUIRES_RESCHEDULING' || item.status === 'CANCELLED'
    return true
  })

  const bookedStarts = useMemo(() => new Set(
    appointments
      .filter((item) => item.appointmentDate === date && item.status !== 'CANCELLED')
      .map((item) => normalizeTime(item.startTime)),
  ), [appointments, date])

  const openStarts = useMemo(() => new Set(openSlots.map((slot) => normalizeTime(slot.startTime))), [openSlots])

  function hourState(start: string): HourState {
    if (pending[start]) return pending[start]
    if (bookedStarts.has(start)) return 'booked'
    if (openStarts.has(start)) return 'open'
    return 'unavailable'
  }

  function toggleHour(start: string) {
    const current = hourState(start)
    if (current === 'booked') return
    setPending((value) => ({ ...value, [start]: current === 'open' ? 'unavailable' : 'open' }))
  }

  async function saveAvailability() {
    if (!token || !profile) return
    const psychiatristId = profile.id
    setSaving(true)
    setError('')
    try {
      const desiredOpen = new Set(CLINIC_HOURS.filter((hour) => hourState(hour) === 'open' || hourState(hour) === 'booked'))
      for (const window of availability) {
        await api(`/api/availability/${window.id}`, { method: 'DELETE' }, token)
      }
      const hours = [...desiredOpen].sort()
      let rangeStart: string | null = null
      let previous: string | null = null
      async function flush(endHour: string) {
        if (!rangeStart) return
        await api('/api/availability', {
          method: 'POST',
          body: JSON.stringify({
            psychiatristId,
            availableDate: date,
            startTime: rangeStart,
            endTime: addHour(endHour),
          }),
        }, token)
      }
      for (const hour of hours) {
        if (!rangeStart) {
          rangeStart = hour
          previous = hour
          continue
        }
        if (previous && addHour(previous) === hour) {
          previous = hour
          continue
        }
        await flush(previous!)
        rangeStart = hour
        previous = hour
      }
      if (previous) await flush(previous)
      await load()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to save availability')
    } finally {
      setSaving(false)
    }
  }

  const weekOpen = openSlots.length
  const todayCount = appointments.filter((item) => item.appointmentDate === today).length
  const updates = appointments.filter((item) => item.status === 'REQUIRES_RESCHEDULING' || item.status === 'CANCELLED').length
  const latest = [...appointments].sort((a, b) => b.id - a.id)[0]

  return (
    <AppShell plant>
      <section className="wrap portal-head">
        <div className="portal-identity">
          <img className="avatar" src={portraitFor(profile?.id ?? 1)} alt="" />
          <div>
            <div className="kicker">Psychiatrist Portal · {profile ? doctorName(profile.firstName, profile.lastName) : user ? doctorName(user.firstName, user.lastName) : ''}</div>
            <h1>Daily schedule & <em>open hours.</em></h1>
          </div>
        </div>
        <a className="btn" href="#manage-slots">Update Availability</a>
      </section>
      <section className="stats">
        <div className="stat"><CalendarIcon /><div><strong>{todayCount} Sessions Today</strong><p className="meta">1-hour consultations scheduled.</p></div></div>
        <div className="stat"><BellIcon /><div><strong>{updates} Schedule Updates</strong><p className="meta">Cancelled or rescheduled visits that need attention.</p></div></div>
        <div className="stat"><ClockIcon /><div><strong>{weekOpen} Open Slots</strong><p className="meta">Visible to patients on the MindCare booking page.</p></div></div>
      </section>
      <section className="wrap split">
        <div>
          {latest && (
            <div className="alert success">
              <div>
                <strong>Recent schedule activity</strong>
                <p>{formatDate(latest.appointmentDate)} · {formatRange(latest.startTime, latest.endTime)} is currently {statusLabel(latest.status).toLowerCase()}.</p>
              </div>
            </div>
          )}
          {error && <p className="error-text">{error}</p>}
          <h2>Assigned Appointments</h2>
          <p className="lede">Review daily and upcoming 1-hour patient sessions.</p>
          <div className="filters">
            {[
              ['all', `All (${appointments.length})`],
              ['today', `Today (${todayCount})`],
              ['upcoming', `Upcoming (${appointments.filter((item) => item.appointmentDate > today).length})`],
              ['updates', `Updates (${updates})`],
            ].map(([key, label]) => (
              <button key={key} className={`chip ${filter === key ? 'active' : ''}`} onClick={() => setFilter(key)}>{label}</button>
            ))}
          </div>
          {loading && <p className="loading">Loading assigned appointments…</p>}
          {!loading && visible.length === 0 && <p className="empty">No appointments in this view yet.</p>}
          {visible.map((item) => (
            <article className="record-row plain" key={item.id}>
              <div>
                <div className="record-title">
                  <span>{formatDate(item.appointmentDate)} · {formatRange(item.startTime, item.endTime)}</span>
                  <span className={statusClass(item.status)}>{statusLabel(item.status)}</span>
                </div>
                <strong>{patients[item.patientId] ? fullName(patients[item.patientId].firstName, patients[item.patientId].lastName) : `Patient #${item.patientId}`}</strong>
                <div className="meta">{item.reason || '1-hour consultation'} · {item.durationMinutes} min</div>
              </div>
              <span className="tiny">{item.status === 'CANCELLED' ? 'Slot Reopened' : 'Consultation'}</span>
            </article>
          ))}
        </div>
        <aside className="rail" id="manage-slots">
          <div className="rail-head">
            <h3>Manage Slots</h3>
            <span className="badge success">1-Hour Blocks</span>
          </div>
          <label className="field">Select date
            <select value={date} onChange={(e) => setDate(e.target.value)}>
              {nextDates(7).map((item) => (
                <option key={item} value={item}>{formatDate(item)}{item === today ? ' (Today)' : ''}</option>
              ))}
            </select>
          </label>
          <p className="tiny">Click a slot to toggle availability</p>
          <div className="stack" style={{ marginTop: 10 }}>
            {CLINIC_HOURS.map((hour) => {
              const state = hourState(hour)
              return (
                <button key={hour} type="button" className="slot-manage slot" onClick={() => toggleHour(hour)} disabled={state === 'booked'} style={{ width: '100%', justifyContent: 'space-between', display: 'flex' }}>
                  <span>{formatRange(hour, addHour(hour))}</span>
                  <span className={state === 'open' ? 'success-text' : 'tiny'}>
                    {state === 'booked' ? 'Booked' : state === 'open' ? 'Open' : 'Unavailable'}
                  </span>
                </button>
              )
            })}
          </div>
          <button className="btn full" style={{ marginTop: 14 }} onClick={() => void saveAvailability()} disabled={saving || !profile}>
            {saving ? 'Saving…' : 'Save Availability'}
          </button>
        </aside>
      </section>
    </AppShell>
  )
}
