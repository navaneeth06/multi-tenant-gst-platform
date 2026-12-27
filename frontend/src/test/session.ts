import { useSession } from '@/lib/session'

export function signIn(permissions: string[] = []) {
  useSession.setState({
    accessToken: 'access',
    refreshToken: 'refresh',
    user: { id: 'u1', name: 'Asha', email: 'asha@abc.test', tenantId: 't1', tenantName: 'ABC Traders' },
    permissions,
  })
}
