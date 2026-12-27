import { useQueryClient } from '@tanstack/react-query'
import { useEffect, useState, type ReactNode } from 'react'
import { api, clearSession, getRefreshToken, refreshSession, saveSession, type Session, type User } from '../api/client'
import { AuthContext } from './useAuth'

export default function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [user, setUser] = useState<User | null>(null)
  const [permissions, setPermissions] = useState<string[]>([])
  const [restoring, setRestoring] = useState(() => getRefreshToken() !== null)

  useEffect(() => {
    if (!restoring) {
      return
    }
    refreshSession().then((session) => {
      setUser(session?.user ?? null)
      setPermissions(session?.permissions ?? [])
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
    setPermissions(session.permissions)
  }

  async function logout() {
    const refreshToken = getRefreshToken()
    clearSession()
    queryClient.clear()
    setUser(null)
    setPermissions([])
    if (refreshToken) {
      await api('/auth/logout', { method: 'POST', body: JSON.stringify({ refreshToken }) }, false).catch(() => {})
    }
  }

  function can(permission: string) {
    return permissions.includes(permission)
  }

  return <AuthContext value={{ user, restoring, can, login, logout }}>{children}</AuthContext>
}
