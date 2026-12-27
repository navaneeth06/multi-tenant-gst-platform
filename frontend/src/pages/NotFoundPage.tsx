import { Link } from 'react-router'

export default function NotFoundPage() {
  return (
    <div>
      <h1 className="text-xl font-semibold text-slate-900">Page not found</h1>
      <Link to="/" className="mt-2 inline-block text-sm text-slate-600 underline">
        Back to dashboard
      </Link>
    </div>
  )
}
