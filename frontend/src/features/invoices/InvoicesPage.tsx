import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { api, type Page } from '@/lib/api'
import { useAuth } from '@/features/auth/useAuth'
import { formatDate, formatMoney } from '@/lib/format'
import StatusBadge from './StatusBadge'
import type { InvoiceSummary } from './types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

const PAGE_SIZE = 20

export default function InvoicesPage() {
  const { can } = useAuth()
  const [params, setParams] = useSearchParams()
  const search = params.get('search') ?? ''
  const page = Math.max(Number(params.get('page')) || 1, 1)

  const [input, setInput] = useState(search)
  const typed = useDebouncedValue(input.trim(), 300)

  useEffect(() => {
    if (typed !== search) {
      setParams(typed ? { search: typed } : {}, { replace: true })
    }
  }, [typed, search, setParams])

  const query = new URLSearchParams({ page: String(page - 1), size: String(PAGE_SIZE) })
  if (search) {
    query.set('search', search)
  }

  const invoices = useQuery({
    queryKey: ['invoices', search, page],
    queryFn: () => api<Page<InvoiceSummary>>(`/invoices?${query}`),
    placeholderData: keepPreviousData,
  })
  const data = invoices.data

  function pageLink(target: number) {
    const next = new URLSearchParams(params)
    next.set('page', String(target))
    return `?${next}`
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-semibold text-slate-900">Invoices</h1>
        {can('invoice:add') && (
          <Link
            to="/invoices/new"
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800"
          >
            New invoice
          </Link>
        )}
      </div>

      <input
        type="search"
        value={input}
        onChange={(e) => setInput(e.target.value)}
        placeholder="Search by invoice number or customer"
        aria-label="Search invoices"
        className="w-full max-w-sm rounded-md border border-slate-300 bg-white px-3 py-2 text-sm focus:border-slate-500 focus:outline-none"
      />

      {invoices.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {invoices.error && <p className="text-sm text-red-600">{invoices.error.message}</p>}
      {data?.totalElements === 0 && (
        <p className="text-sm text-slate-500">{search ? `No invoices match "${search}".` : 'No invoices yet.'}</p>
      )}

      {data && data.content.length > 0 && (
        <>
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
                {data.content.map((invoice) => (
                  <tr key={invoice.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3">
                      <Link to={`/invoices/${invoice.id}`} className="font-medium text-slate-900 hover:underline">
                        {invoice.invoiceNumber}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      {invoice.invoiceDate && formatDate(invoice.invoiceDate)}
                    </td>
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

          <div className="flex items-center justify-between text-sm text-slate-600">
            <span>
              {(page - 1) * PAGE_SIZE + 1}–{(page - 1) * PAGE_SIZE + data.content.length} of {data.totalElements}
            </span>
            {data.totalPages > 1 && (
              <div className="flex gap-2">
                <PageButton to={pageLink(page - 1)} disabled={page <= 1}>
                  Previous
                </PageButton>
                <PageButton to={pageLink(page + 1)} disabled={page >= data.totalPages}>
                  Next
                </PageButton>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  )
}

function PageButton({ to, disabled, children }: { to: string; disabled: boolean; children: string }) {
  const className = 'rounded-md border border-slate-300 bg-white px-3 py-1.5'
  if (disabled) {
    return <span className={`${className} opacity-50`}>{children}</span>
  }
  return (
    <Link to={to} className={`${className} hover:bg-slate-50`}>
      {children}
    </Link>
  )
}
