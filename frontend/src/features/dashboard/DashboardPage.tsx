import { useAuth } from '@/features/auth/useAuth'

export default function DashboardPage() {
  const { user } = useAuth()

  return <h1 className="text-xl font-semibold text-slate-900">Welcome, {user?.name}</h1>
}
