import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api } from '../api/client'
import { useAuth } from '../auth/useAuth'
import { formatDate, formatMoney } from './format'
import StatusBadge from './StatusBadge'
import type { Invoice } from './types'

export default function InvoicesPage() {
  const { can } = useAuth()
  const invoices = useQuery({ queryKey: ['invoices'], queryFn: () => api<Invoice[]>('/invoices') })
  const newestFirst = invoices.data?.toSorted((a, b) => (b.createdAt ?? '').localeCompare(a.createdAt ?? ''))

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-xl font-semibold text-slate-900">Invoices</h1>
        {can('invoice:add') && (
          <Link to="/invoices/new" className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800">
            New invoice
          </Link>
        )}
      </div>

      {invoices.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {invoices.error && <p className="text-sm text-red-600">{invoices.error.message}</p>}
      {newestFirst?.length === 0 && <p className="text-sm text-slate-500">No invoices yet.</p>}

      {newestFirst && newestFirst.length > 0 && (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 text-slate-500">
              <tr>
                <th className="px-4 py-3 font-medium">Number</th>
                <th className="px-4 py-3 font-medium">Date</th>
                <th className="px-4 py-3 font-medium">Customer</th>
                <th className="px-4 py-3 font-medium">Branch</th>
                <th className="px-4 py-3 text-right font-medium">Total</th>
                <th className="px-4 py-3 font-medium">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {newestFirst.map((invoice) => (
                <tr key={invoice.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3">
                    <Link to={`/invoices/${invoice.id}`} className="font-medium text-slate-900 hover:underline">
                      {invoice.invoiceNumber}
                    </Link>
                  </td>
                  <td className="px-4 py-3 text-slate-600">{invoice.invoiceDate && formatDate(invoice.invoiceDate)}</td>
                  <td className="px-4 py-3">{invoice.customerName}</td>
                  <td className="px-4 py-3 text-slate-600">{invoice.branchName}</td>
                  <td className="px-4 py-3 text-right">{formatMoney(invoice.grandTotal)}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={invoice.status} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
