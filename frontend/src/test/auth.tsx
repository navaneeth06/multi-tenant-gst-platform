import type { ReactNode } from 'react'
import { AuthContext, type AuthContextValue } from '@/features/auth/useAuth'

export function withAuth(children: ReactNode, auth: Partial<AuthContextValue> = {}) {
  const value: AuthContextValue = {
    user: { id: 'u1', name: 'Asha', email: 'asha@abc.test', tenantId: 't1', tenantName: 'ABC Traders' },
    restoring: false,
    can: () => true,
    login: async () => {},
    logout: async () => {},
    ...auth,
  }
  return <AuthContext value={value}>{children}</AuthContext>
}
