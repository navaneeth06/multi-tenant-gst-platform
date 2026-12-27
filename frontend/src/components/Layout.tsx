import { NavLink, Outlet, useNavigate } from 'react-router'
import Button from '@/components/ui/Button'
import { useAuth } from '@/features/auth/useAuth'

const navigation = [
  { to: '/', label: 'Dashboard' },
  { to: '/invoices', label: 'Invoices', permission: 'invoice:view' },
  { to: '/customers', label: 'Customers', permission: 'customer:view' },
  { to: '/products', label: 'Products', permission: 'product:view' },
  { to: '/branches', label: 'Branches', permission: 'branch:view' },
  { to: '/gst-registrations', label: 'GST registrations', permission: 'gst-registration:view' },
  { to: '/users', label: 'Users', permission: 'user:view' },
  { to: '/roles', label: 'Roles', permission: 'role-permission:view' },
]

function linkClass({ isActive }: { isActive: boolean }) {
  return `block whitespace-nowrap rounded-md px-3 py-2 text-sm ${
    isActive ? 'bg-slate-800 text-white' : 'text-slate-300 hover:bg-slate-800 hover:text-white'
  }`
}

export default function Layout() {
  const { user, can, logout } = useAuth()
  const navigate = useNavigate()
  const links = navigation.filter((item) => !item.permission || can(item.permission))

  async function signOut() {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="flex min-h-screen bg-slate-50">
      <aside className="sticky top-0 hidden h-screen w-56 shrink-0 overflow-y-auto bg-slate-900 p-4 md:block">
        <p className="mb-6 px-3 font-semibold text-white">GST Platform</p>
        <nav className="space-y-1">
          {links.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.to === '/'} className={linkClass}>
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between border-b border-slate-200 bg-white px-6 py-3">
          <p className="font-medium text-slate-900">{user?.tenantName ?? 'Platform admin'}</p>
          <div className="flex items-center gap-4 text-sm">
            <span className="text-slate-600">{user?.name}</span>
            <Button variant="secondary" onClick={signOut}>
              Sign out
            </Button>
          </div>
        </header>

        <nav className="flex gap-1 overflow-x-auto bg-slate-900 p-2 md:hidden">
          {links.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.to === '/'} className={linkClass}>
              {item.label}
            </NavLink>
          ))}
        </nav>

        <main className="flex-1 p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
