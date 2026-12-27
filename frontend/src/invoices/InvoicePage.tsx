import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { api } from '../api/client'
import { formatDate, formatMoney } from './format'
import InvoiceTotals from './InvoiceTotals'
import StatusBadge from './StatusBadge'
import type { Invoice } from './types'

export default function InvoicePage() {
  const { id } = useParams()
  const { data: invoice, error } = useQuery({
    queryKey: ['invoices', id],
    queryFn: () => api<Invoice>(`/invoices/${id}`),
    // The outbox worker registers new invoices in the background.
    refetchInterval: (query) => (query.state.data?.status === 'PENDING_IRN' ? 3000 : false),
  })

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

      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 text-slate-500">
            <tr>
              <th className="px-4 py-3 font-medium">Product</th>
              <th className="px-4 py-3 text-right font-medium">Qty</th>
              <th className="px-4 py-3 text-right font-medium">Price</th>
              <th className="px-4 py-3 text-right font-medium">GST</th>
              <th className="px-4 py-3 text-right font-medium">Taxable</th>
              {intraState ? (
                <>
                  <th className="px-4 py-3 text-right font-medium">CGST</th>
                  <th className="px-4 py-3 text-right font-medium">SGST</th>
                </>
              ) : (
                <th className="px-4 py-3 text-right font-medium">IGST</th>
              )}
              <th className="px-4 py-3 text-right font-medium">Total</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {invoice.items.map((item) => (
              <tr key={item.id}>
                <td className="px-4 py-3">{item.productName}</td>
                <td className="px-4 py-3 text-right">{item.quantity}</td>
                <td className="px-4 py-3 text-right">{formatMoney(item.unitPrice)}</td>
                <td className="px-4 py-3 text-right">{item.gstRate}%</td>
                <td className="px-4 py-3 text-right">{formatMoney(item.lineSubtotal)}</td>
                {intraState ? (
                  <>
                    <td className="px-4 py-3 text-right">{formatMoney(item.lineCgst)}</td>
                    <td className="px-4 py-3 text-right">{formatMoney(item.lineSgst)}</td>
                  </>
                ) : (
                  <td className="px-4 py-3 text-right">{formatMoney(item.lineIgst)}</td>
                )}
                <td className="px-4 py-3 text-right">{formatMoney(item.lineTotal)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="ml-auto max-w-xs">
        <InvoiceTotals invoice={invoice} />
      </div>
    </div>
  )
}
