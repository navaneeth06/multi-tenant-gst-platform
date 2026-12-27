import { useActionState } from 'react'
import { Navigate, useLocation } from 'react-router'
import Button from '@/components/ui/Button'
import { inputClass } from '@/components/ui/styles'
import { ApiError } from '@/lib/api'
import { useAuth } from './useAuth'

// Seeded on the server with --seed=demo
const demo = { email: 'demo@example.com', password: 'Demo@1234' }

export default function LoginPage() {
  const { user, login } = useAuth()
  const location = useLocation()
  const from: string = location.state?.from ?? '/'

  const [state, submit, submitting] = useActionState(
    async (_: { email: string; error: string | null }, form: FormData) => {
      const email = String(form.get('email'))
      try {
        await login(email, String(form.get('password')))
        return { email, error: null }
      } catch (e) {
        return { email, error: e instanceof ApiError ? e.message : 'Could not reach the server' }
      }
    },
    { email: '', error: null },
  )

  if (user) {
    return <Navigate to={from} replace />
  }

  return (
    <main className="flex min-h-screen flex-col items-center justify-center gap-4 bg-slate-50 px-4">
      <form
        action={submit}
        className="w-full max-w-sm space-y-4 rounded-lg border border-slate-200 bg-white p-8 shadow-sm"
      >
        <h1 className="text-xl font-semibold text-slate-900">Sign in</h1>

        <label className="block">
          <span className="text-sm text-slate-700">Email</span>
          <input
            name="email"
            type="email"
            defaultValue={state.email}
            autoComplete="email"
            required
            className={`mt-1 ${inputClass}`}
          />
        </label>

        <label className="block">
          <span className="text-sm text-slate-700">Password</span>
          <input
            name="password"
            type="password"
            autoComplete="current-password"
            required
            className={`mt-1 ${inputClass}`}
          />
        </label>

        {state.error && <p className="text-sm text-red-600">{state.error}</p>}

        <Button type="submit" disabled={submitting} className="w-full">
          {submitting ? 'Signing in...' : 'Sign in'}
        </Button>
      </form>

      <form
        action={submit}
        className="w-full max-w-sm space-y-3 rounded-lg border border-slate-200 bg-white p-6 text-sm text-slate-600"
      >
        <input type="hidden" name="email" value={demo.email} />
        <input type="hidden" name="password" value={demo.password} />
        <p>
          Just looking around? Sign in to a sample business as {demo.email} with password {demo.password}.
        </p>
        <Button type="submit" variant="secondary" disabled={submitting} className="w-full">
          Use demo account
        </Button>
      </form>
    </main>
  )
}
