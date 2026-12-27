import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './useAuth'

export default function RequireAuth() {
  const { user, restoring } = useAuth()
  const location = useLocation()

  if (restoring) {
    return null
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <Outlet />
}
