import { Link, useNavigate } from 'react-router'
import Pagination from '@/components/ui/Pagination'
import Table, { type Column } from '@/components/ui/Table'
import { buttonClass, inputClass } from '@/components/ui/styles'
import { useAuth } from '@/features/auth/useAuth'
import { formatDate, formatMoney } from '@/lib/format'
import { useListParams } from '@/lib/useListParams'
import { useInvoices } from './api'
import StatusBadge from './StatusBadge'
import type { InvoiceSummary } from './types'

const columns: Column<InvoiceSummary>[] = [
  {
    header: 'Number',
    cell: (invoice) => (
      <Link to={`/invoices/${invoice.id}`} className="font-medium text-sky-600 hover:underline">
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
  const navigate = useNavigate()
  const { search, page, size, input, setInput, pageHref, changeSize } = useListParams()

  const invoices = useInvoices(search, page, size)
  const data = invoices.data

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
          <Table
            columns={columns}
            rows={data.content}
            rowKey={(invoice) => invoice.id!}
            onRowClick={(invoice) => navigate(`/invoices/${invoice.id}`)}
          />

          <Pagination
            page={page}
            size={size}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            shownOnPage={data.content.length}
            pageHref={pageHref}
            onSizeChange={changeSize}
          />
        </>
      )}
    </div>
  )
}
