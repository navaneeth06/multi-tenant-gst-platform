import { Outlet } from 'react-router'
import { useAuth } from './useAuth'

export default function RequirePermission({ permission }: { permission: string }) {
  const { can } = useAuth()

  if (!can(permission)) {
    return <p className="text-sm text-slate-600">You don't have access to this page.</p>
  }
  return <Outlet />
}
