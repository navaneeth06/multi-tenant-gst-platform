import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export type User = {
  id: string
  name: string
  email: string
  tenantId: string | null
  tenantName: string | null
}

export type Session = {
  accessToken: string
  refreshToken: string
  user: User
  permissions: string[]
}

type SessionState = {
  accessToken: string | null
  refreshToken: string | null
  user: User | null
  permissions: string[]
  start: (session: Session) => void
  end: () => void
}

const signedOut = { accessToken: null, refreshToken: null, user: null, permissions: [] }

export const useSession = create<SessionState>()(
  persist(
    (set) => ({
      ...signedOut,
      start: ({ accessToken, refreshToken, user, permissions }) =>
        set({ accessToken, refreshToken, user, permissions }),
      end: () => set(signedOut),
    }),
    // Only the refresh token is saved; the access token stays in memory and is renewed after a reload.
    { name: 'session', partialize: (state) => ({ refreshToken: state.refreshToken }) },
  ),
)
