export function doctorName(firstName: string, lastName: string) {
  return `Dr. ${firstName} ${lastName}`
}

export function fullName(firstName?: string, lastName?: string) {
  return `${firstName ?? ''} ${lastName ?? ''}`.trim()
}

export function initials(firstName?: string, lastName?: string) {
  return `${firstName?.[0] ?? ''}${lastName?.[0] ?? ''}`.toUpperCase()
}

export function isoDate(date: Date) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

export function nextDates(count: number, from = new Date()) {
  return Array.from({ length: count }, (_, offset) => {
    const date = new Date(from)
    date.setDate(from.getDate() + offset)
    return isoDate(date)
  })
}

export function formatDate(value: string) {
  return new Date(`${value}T00:00:00`).toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
  })
}

export function formatLongDate(value: string) {
  return new Date(`${value}T00:00:00`).toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'short',
    day: 'numeric',
  })
}

export function monthLabel(date = new Date()) {
  return date.toLocaleDateString('en-US', { month: 'long', year: 'numeric' })
}

export function normalizeTime(value: string) {
  return value.slice(0, 5)
}

export function formatTime(value: string) {
  const [hours, minutes] = normalizeTime(value).split(':').map(Number)
  const date = new Date()
  date.setHours(hours, minutes, 0, 0)
  return date.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' })
}

export function formatRange(start: string, end: string) {
  return `${formatTime(start)} – ${formatTime(end)}`
}

export function addHour(start: string) {
  const [hours, minutes] = normalizeTime(start).split(':').map(Number)
  const date = new Date()
  date.setHours(hours + 1, minutes, 0, 0)
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

export function money(amount: number, currency = 'ETB') {
  return `${Number(amount).toLocaleString()} ${currency}`
}

export function portraitFor(id: number) {
  return `/images/psychiatrist-${((Math.max(id, 1) - 1) % 4) + 1}.png`
}

export function specialtyLine(names: string[]) {
  return names.filter(Boolean).join(' · ') || 'Psychiatry'
}

export function statusLabel(status: string) {
  switch (status) {
    case 'CONFIRMED':
      return 'Confirmed'
    case 'PAYMENT_SUBMITTED':
      return 'Pending Verification'
    case 'PENDING_PAYMENT':
      return 'Pending Payment'
    case 'PAYMENT_VERIFIED':
      return 'Payment Verified'
    case 'PAYMENT_REJECTED':
      return 'Receipt Rejected'
    case 'REQUIRES_RESCHEDULING':
      return 'Reschedule Needed'
    case 'CANCELLED':
      return 'Cancelled'
    default:
      return status
  }
}

export function statusClass(status: string) {
  if (status === 'CONFIRMED' || status === 'PAYMENT_VERIFIED') return 'badge success'
  if (status === 'PAYMENT_REJECTED' || status === 'CANCELLED') return 'badge error'
  return 'badge warning'
}

export const CLINIC_HOURS = ['09:00', '10:00', '11:00', '13:00', '14:00', '15:00', '16:00']
