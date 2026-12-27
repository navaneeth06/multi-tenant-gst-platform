import { useEffect } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router'
import { refreshSession } from '@/lib/api'
import { useSession } from '@/lib/session'

export default function RequireAuth() {
  const user = useSession((state) => state.user)
  const refreshToken = useSession((state) => state.refreshToken)
  const location = useLocation()
  const restoring = user === null && refreshToken !== null

  useEffect(() => {
    if (restoring) {
      refreshSession()
    }
  }, [restoring])

  if (restoring) {
    return null
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <Outlet />
}
