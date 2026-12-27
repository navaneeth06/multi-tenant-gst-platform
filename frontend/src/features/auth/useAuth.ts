import { api } from '@/lib/api'
import { queryClient } from '@/lib/queryClient'
import { useSession, type Session } from '@/lib/session'

async function login(email: string, password: string) {
  const session = await api<Session>(
    '/auth/login',
    { method: 'POST', body: JSON.stringify({ email, password }) },
    false,
  )
  useSession.getState().start(session)
}

async function logout() {
  const { refreshToken, end } = useSession.getState()
  end()
  queryClient.clear()
  if (refreshToken) {
    await api('/auth/logout', { method: 'POST', body: JSON.stringify({ refreshToken }) }, false).catch(() => {})
  }
}

export function useAuth() {
  const user = useSession((state) => state.user)
  const permissions = useSession((state) => state.permissions)
  const can = (permission: string) => permissions.includes(permission)
  return { user, can, login, logout }
}
