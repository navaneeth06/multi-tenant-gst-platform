import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import Table, { type Column } from '@/components/ui/Table'
import { buttonClass, inputClass } from '@/components/ui/styles'
import { useAuth } from '@/features/auth/useAuth'
import { formatDate, formatMoney } from '@/lib/format'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import { PAGE_SIZE, useInvoices } from './api'
import StatusBadge from './StatusBadge'
import type { InvoiceSummary } from './types'

const columns: Column<InvoiceSummary>[] = [
  {
    header: 'Number',
    cell: (invoice) => (
      <Link to={`/invoices/${invoice.id}`} className="font-medium text-slate-900 hover:underline">
        {invoice.invoiceNumber}
      </Link>
    ),
  },
  { header: 'Date', cell: (invoice) => invoice.invoiceDate && formatDate(invoice.invoiceDate) },
  { header: 'Customer', cell: (invoice) => invoice.customerName },
  { header: 'Branch', cell: (invoice) => invoice.branchName },
  { header: 'Total', cell: (invoice) => formatMoney(invoice.grandTotal), align: 'right' },
  { header: 'Status', cell: (invoice) => <StatusBadge status={invoice.status} /> },
]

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

  const invoices = useInvoices(search, page)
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
          <Link to="/invoices/new" className={buttonClass()}>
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
        className={`${inputClass} max-w-sm`}
      />

      {invoices.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {invoices.error && <p className="text-sm text-red-600">{invoices.error.message}</p>}
      {data?.totalElements === 0 && (
        <p className="text-sm text-slate-500">{search ? `No invoices match "${search}".` : 'No invoices yet.'}</p>
      )}

      {data && data.content.length > 0 && (
        <>
          <Table columns={columns} rows={data.content} rowKey={(invoice) => invoice.id!} />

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
  if (disabled) {
    return <span className={`${buttonClass('secondary')} opacity-50`}>{children}</span>
  }
  return (
    <Link to={to} className={buttonClass('secondary')}>
      {children}
    </Link>
  )
}
