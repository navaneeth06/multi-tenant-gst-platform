import { useEffect, useState, type ReactNode } from 'react'
import { api, clearSession, getRefreshToken, refreshSession, saveSession, type Session, type User } from '../api/client'
import { AuthContext } from './useAuth'

export default function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [restoring, setRestoring] = useState(() => getRefreshToken() !== null)

  useEffect(() => {
    if (!restoring) {
      return
    }
    refreshSession().then((session) => {
      setUser(session?.user ?? null)
      setRestoring(false)
    })
  }, [restoring])

  async function login(email: string, password: string) {
    const session = await api<Session>(
      '/auth/login',
      { method: 'POST', body: JSON.stringify({ email, password }) },
      false,
    )
    saveSession(session)
    setUser(session.user)
  }

  async function logout() {
    const refreshToken = getRefreshToken()
    clearSession()
    setUser(null)
    if (refreshToken) {
      await api('/auth/logout', { method: 'POST', body: JSON.stringify({ refreshToken }) }, false).catch(() => {})
    }
  }

  return <AuthContext value={{ user, restoring, login, logout }}>{children}</AuthContext>
}
