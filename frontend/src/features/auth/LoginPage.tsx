import { useActionState } from 'react'
import { Navigate, useLocation } from 'react-router'
import Button from '@/components/ui/Button'
import { inputClass } from '@/components/ui/styles'
import { ApiError } from '@/lib/api'
import { useAuth } from './useAuth'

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
    <main className="flex min-h-screen items-center justify-center bg-slate-50 px-4">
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
    </main>
  )
}
