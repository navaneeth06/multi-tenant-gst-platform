import { useAuth } from '../auth/useAuth'

export default function HomePage() {
  const { user, logout } = useAuth()

  return (
    <main className="p-8">
      <p className="text-slate-700">
        Signed in as <span className="font-medium">{user?.name}</span>
        {user?.tenantName && <> at {user.tenantName}</>}
      </p>
      <button onClick={logout} className="mt-4 rounded-md border border-slate-300 px-3 py-1.5 text-sm hover:bg-slate-50">
        Sign out
      </button>
    </main>
  )
}
