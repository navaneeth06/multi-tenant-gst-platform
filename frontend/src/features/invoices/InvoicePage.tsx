import { Link, useParams } from 'react-router'
import Table, { type Column } from '@/components/ui/Table'
import { formatDate, formatMoney } from '@/lib/format'
import { useInvoice } from './api'
import InvoiceTotals from './InvoiceTotals'
import StatusBadge from './StatusBadge'
import type { InvoiceItem } from './types'

export default function InvoicePage() {
  const { id } = useParams()
  const { data: invoice, error } = useInvoice(id!)

  if (error) {
    return <p className="text-sm text-red-600">{error.message}</p>
  }
  if (!invoice) {
    return <p className="text-sm text-slate-500">Loading...</p>
  }

  const intraState = invoice.taxType === 'INTRA_STATE'

  return (
    <div className="max-w-4xl space-y-6">
      <Link to="/invoices" className="text-sm text-slate-600 hover:underline">
        ← Invoices
      </Link>

      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">{invoice.invoiceNumber}</h1>
          <p className="text-sm text-slate-600">{invoice.invoiceDate && formatDate(invoice.invoiceDate)}</p>
        </div>
        <StatusBadge status={invoice.status} />
      </div>

      <div className="grid gap-4 rounded-lg border border-slate-200 bg-white p-4 text-sm sm:grid-cols-3">
        <div>
          <p className="text-slate-500">Customer</p>
          <p className="font-medium">{invoice.customerName}</p>
        </div>
        <div>
          <p className="text-slate-500">Branch</p>
          <p className="font-medium">{invoice.branchName}</p>
        </div>
        <div>
          <p className="text-slate-500">Tax</p>
          <p className="font-medium">{intraState ? 'CGST + SGST (same state)' : 'IGST (other state)'}</p>
        </div>
        {invoice.irn && (
          <div className="sm:col-span-3">
            <p className="text-slate-500">IRN</p>
            <p className="break-all font-mono text-xs">{invoice.irn}</p>
          </div>
        )}
      </div>

      <Table columns={itemColumns(intraState)} rows={invoice.items} rowKey={(item) => item.id ?? item.productId} />

      <div className="ml-auto max-w-xs">
        <InvoiceTotals invoice={invoice} />
      </div>
    </div>
  )
}

function itemColumns(intraState: boolean): Column<InvoiceItem>[] {
  const taxColumns: Column<InvoiceItem>[] = intraState
    ? [
        { header: 'CGST', cell: (item) => formatMoney(item.lineCgst), align: 'right' },
        { header: 'SGST', cell: (item) => formatMoney(item.lineSgst), align: 'right' },
      ]
    : [{ header: 'IGST', cell: (item) => formatMoney(item.lineIgst), align: 'right' }]

  return [
    { header: 'Product', cell: (item) => item.productName },
    { header: 'Qty', cell: (item) => item.quantity, align: 'right' },
    { header: 'Price', cell: (item) => formatMoney(item.unitPrice), align: 'right' },
    { header: 'GST', cell: (item) => `${item.gstRate}%`, align: 'right' },
    { header: 'Taxable', cell: (item) => formatMoney(item.lineSubtotal), align: 'right' },
    ...taxColumns,
    { header: 'Total', cell: (item) => formatMoney(item.lineTotal), align: 'right' },
  ]
}
