export type Role = 'PATIENT' | 'RECEPTIONIST' | 'PSYCHIATRIST' | 'ADMINISTRATOR'

export type User = {
  id: number
  email: string
  firstName: string
  lastName: string
  phoneNumber?: string | null
  active: boolean
  roles: Role[]
}

export type AuthResponse = {
  accessToken: string
  tokenType: string
  expiresInMs: number
  user: User
}

export type ClinicInfo = {
  name: string
  description: string
  address: string
  city: string
  phoneNumber: string
  email: string
  openingHours: string
}

export type Specialization = { id: number; name: string; description?: string }

export type Psychiatrist = {
  id: number
  userId: number
  firstName: string
  lastName: string
  licenseNumber: string
  bio?: string | null
  phoneNumber?: string | null
  active: boolean
  specializations: Specialization[]
}

export type Fee = {
  id: number
  psychiatristId?: number | null
  amount: number
  currency: string
  durationMinutes: number
  active: boolean
}

export type Slot = {
  psychiatristId: number
  date: string
  startTime: string
  endTime: string
  durationMinutes: number
}

export type AppointmentStatus =
  | 'PENDING_PAYMENT'
  | 'PAYMENT_SUBMITTED'
  | 'PAYMENT_VERIFIED'
  | 'PAYMENT_REJECTED'
  | 'CONFIRMED'
  | 'REQUIRES_RESCHEDULING'
  | 'CANCELLED'

export type Appointment = {
  id: number
  patientId: number
  psychiatristId: number
  psychiatristUserId: number
  appointmentDate: string
  startTime: string
  endTime: string
  durationMinutes: number
  feeAmount: number
  currency: string
  status: AppointmentStatus
  bookingType: 'ONLINE' | 'WALK_IN'
  reason?: string | null
}

export type PaymentProof = {
  id: number
  appointmentId: number
  originalFilename: string
  contentType: string
  status: 'SUBMITTED' | 'VERIFIED' | 'REJECTED'
  reviewNote?: string | null
}

export type Availability = {
  id: number
  psychiatristId: number
  availableDate: string
  startTime: string
  endTime: string
}

export type Page<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
}

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function parseError(response: Response): Promise<string> {
  try {
    const body = await response.json()
    return body.detail || body.title || body.message || 'Request failed'
  } catch {
    return 'Request failed'
  }
}

export async function api<T>(path: string, options: RequestInit = {}, token?: string | null): Promise<T> {
  const headers = new Headers(options.headers)
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers })
  if (!response.ok) {
    throw new ApiError(response.status, await parseError(response))
  }
  if (response.status === 204) return undefined as T
  const text = await response.text()
  return text ? (JSON.parse(text) as T) : (undefined as T)
}

export async function apiBlob(path: string, token: string): Promise<Blob> {
  const response = await fetch(`${API_BASE}${path}`, {
    headers: { Authorization: `Bearer ${token}` },
  })
  if (!response.ok) {
    throw new ApiError(response.status, await parseError(response))
  }
  return response.blob()
}
