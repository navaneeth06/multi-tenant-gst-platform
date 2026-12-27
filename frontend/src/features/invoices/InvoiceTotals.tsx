import { formatMoney } from '@/lib/format'
import type { Invoice } from './types'

export default function InvoiceTotals({ invoice }: { invoice: Invoice }) {
  const rows: [string, number][] =
    invoice.taxType === 'INTRA_STATE'
      ? [
          ['CGST', invoice.totalCgst],
          ['SGST', invoice.totalSgst],
        ]
      : [['IGST', invoice.totalIgst]]

  return (
    <dl className="space-y-1 text-sm">
      <div className="flex justify-between">
        <dt className="text-slate-600">Taxable amount</dt>
        <dd>{formatMoney(invoice.subtotal)}</dd>
      </div>
      {rows.map(([label, amount]) => (
        <div key={label} className="flex justify-between">
          <dt className="text-slate-600">{label}</dt>
          <dd>{formatMoney(amount)}</dd>
        </div>
      ))}
      <div className="flex justify-between border-t border-slate-200 pt-2 text-base font-semibold">
        <dt>Total</dt>
        <dd>{formatMoney(invoice.grandTotal)}</dd>
      </div>
    </dl>
  )
}
