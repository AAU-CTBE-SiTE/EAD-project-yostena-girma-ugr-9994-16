import { createContext, useContext, useMemo, useState, type ReactNode } from 'react'
import { api, type AuthResponse, type Role, type User } from './api'

type AuthContextValue = {
  token: string | null
  user: User | null
  login: (email: string, password: string) => Promise<User>
  register: (payload: {
    firstName: string
    lastName: string
    email: string
    password: string
    phoneNumber?: string
  }) => Promise<void>
  logout: () => void
  hasRole: (role: Role) => boolean
}

const AuthContext = createContext<AuthContextValue | null>(null)
const TOKEN_KEY = 'mindcare.token'
const USER_KEY = 'mindcare.user'

function readUser(): User | null {
  const raw = localStorage.getItem(USER_KEY)
  return raw ? (JSON.parse(raw) as User) : null
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(localStorage.getItem(TOKEN_KEY))
  const [user, setUser] = useState<User | null>(readUser)

  const value = useMemo<AuthContextValue>(() => ({
    token,
    user,
    async login(email, password) {
      const response = await api<AuthResponse>('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
      })
      localStorage.setItem(TOKEN_KEY, response.accessToken)
      localStorage.setItem(USER_KEY, JSON.stringify(response.user))
      setToken(response.accessToken)
      setUser(response.user)
      return response.user
    },
    async register(payload) {
      await api('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify(payload),
      })
    },
    logout() {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      setToken(null)
      setUser(null)
    },
    hasRole(role) {
      return Boolean(user?.roles.includes(role))
    },
  }), [token, user])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('AuthProvider is required')
  return context
}

export function homeFor(user: User | null): string {
  if (!user) return '/'
  if (user.roles.includes('ADMINISTRATOR')) return '/staff/admin'
  if (user.roles.includes('RECEPTIONIST')) return '/staff/reception'
  if (user.roles.includes('PSYCHIATRIST')) return '/staff/psychiatrist'
  return '/appointments'
}
