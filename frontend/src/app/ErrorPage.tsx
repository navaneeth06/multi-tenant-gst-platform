import { Link, useRouteError } from 'react-router'

export default function ErrorPage() {
  const error = useRouteError()
  console.error(error)

  return (
    <div className="p-6">
      <h1 className="text-xl font-semibold text-slate-900">Something went wrong</h1>
      <p className="mt-1 text-sm text-slate-600">Try again, or go back to the dashboard.</p>
      <div className="mt-3 flex gap-4 text-sm">
        <button onClick={() => window.location.reload()} className="text-slate-700 underline">
          Reload
        </button>
        <Link to="/" className="text-slate-700 underline">
          Dashboard
        </Link>
      </div>
    </div>
  )
}
