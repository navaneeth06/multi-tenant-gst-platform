import type { InvoiceStatus } from './types'

const styles: Record<InvoiceStatus, [string, string]> = {
  DRAFT: ['Draft', 'bg-slate-100 text-slate-700'],
  CONFIRMED: ['Confirmed', 'bg-slate-100 text-slate-700'],
  PENDING_IRN: ['Pending IRN', 'bg-amber-100 text-amber-800'],
  IRN_GENERATED: ['IRN generated', 'bg-green-100 text-green-800'],
  IRN_FAILED: ['IRN failed', 'bg-red-100 text-red-800'],
  CANCELLED: ['Cancelled', 'bg-slate-100 text-slate-500'],
}

export default function StatusBadge({ status }: { status: InvoiceStatus }) {
  const [label, className] = styles[status]
  return <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${className}`}>{label}</span>
}
