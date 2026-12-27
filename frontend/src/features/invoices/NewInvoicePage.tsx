import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import Button from '@/components/ui/Button'
import Select from '@/components/ui/Select'
import { inputClass } from '@/components/ui/styles'
import type { Customer } from '@/features/customers/api'
import CustomerSelect from '@/features/customers/CustomerSelect'
import type { Product } from '@/features/products/api'
import ProductSelect from '@/features/products/ProductSelect'
import { formatMoney } from '@/lib/format'
import { useCreateInvoice, useInvoiceBranches, useInvoicePreview } from './api'
import InvoiceTotals from './InvoiceTotals'

type Line = { key: string; product: Product | null; quantity: string }

// Shared by the branch/customer row, the headings and the lines, so their columns line up.
const columns = 'sm:grid-cols-[1fr_7rem_9rem_4rem_2rem]'

const newLine = (): Line => ({ key: crypto.randomUUID(), product: null, quantity: '1' })

export default function NewInvoicePage() {
  const navigate = useNavigate()

  const [branchId, setBranchId] = useState('')
  const [customer, setCustomer] = useState<Customer | null>(null)
  const [lines, setLines] = useState([newLine()])
  // Sent with every attempt, so a double click or a retry can't create a second invoice.
  const [idempotencyKey] = useState(() => crypto.randomUUID())

  const branches = useInvoiceBranches()

  const items = lines.flatMap((line) =>
    line.product && Number(line.quantity) > 0 ? [{ productId: line.product.id, quantity: Number(line.quantity) }] : [],
  )
  const request = branchId && customer && items.length > 0 ? { branchId, customerId: customer.id, items } : null

  const preview = useInvoicePreview(request)
  const create = useCreateInvoice(idempotencyKey)

  function updateLine(key: string, change: Partial<Line>) {
    setLines((current) => current.map((line) => (line.key === key ? { ...line, ...change } : line)))
  }

  return (
    <div className="max-w-4xl space-y-6">
      <Link to="/invoices" className="text-sm text-slate-600 hover:underline">
        ← Invoices
      </Link>
      <h1 className="text-xl font-semibold text-slate-900">New invoice</h1>

      {branches.error && <p className="text-sm text-red-600">{branches.error.message}</p>}

      <form
        onSubmit={(event) => {
          event.preventDefault()
          if (request) {
            create.mutate(request, { onSuccess: (invoice) => navigate(`/invoices/${invoice.id}`, { replace: true }) })
          }
        }}
        className="space-y-6"
      >
        <div className={`grid gap-3 ${columns}`}>
          <label className="block">
            <span className="text-sm text-slate-700">Branch</span>
            <div className="mt-1">
              <Select value={branchId} onChange={(e) => setBranchId(e.target.value)} required>
                <option value="">Select a branch</option>
                {branches.data?.map((branch) => (
                  <option key={branch.id} value={branch.id}>
                    {branch.name} ({branch.gstin})
                  </option>
                ))}
              </Select>
            </div>
          </label>

          <div className="sm:col-span-4">
            <span className="text-sm text-slate-700">Customer</span>
            <div className="mt-1">
              <CustomerSelect value={customer} onChange={setCustomer} />
            </div>
          </div>
        </div>

        <div className="space-y-2">
          <div className={`hidden gap-3 text-sm text-slate-500 sm:grid ${columns}`}>
            <span>Product</span>
            <span>Quantity</span>
            <span className="text-right">Price</span>
            <span className="text-right">GST</span>
          </div>

          {lines.map((line) => (
            <div key={line.key} className={`grid grid-cols-[1fr_7rem_2rem] items-center gap-3 ${columns}`}>
              <ProductSelect value={line.product} onChange={(product) => updateLine(line.key, { product })} />
              <input
                type="number"
                min="0.0001"
                step="any"
                value={line.quantity}
                onChange={(e) => updateLine(line.key, { quantity: e.target.value })}
                aria-label="Quantity"
                className={inputClass}
              />
              <span className="hidden text-right text-sm text-slate-600 sm:block">
                {line.product && `${formatMoney(line.product.price)} / ${line.product.unitName}`}
              </span>
              <span className="hidden text-right text-sm text-slate-600 sm:block">
                {line.product && `${line.product.gstRatePercent}%`}
              </span>
              <button
                type="button"
                onClick={() => setLines((current) => current.filter((l) => l.key !== line.key))}
                disabled={lines.length === 1}
                aria-label="Remove line"
                className="text-slate-400 hover:text-red-600 disabled:invisible"
              >
                ✕
              </button>
            </div>
          ))}

          <button
            type="button"
            onClick={() => setLines((current) => [...current, newLine()])}
            className="text-sm font-medium text-slate-700 hover:underline"
          >
            + Add line
          </button>
        </div>

        <div className="flex flex-col gap-4 border-t border-slate-200 pt-6 sm:flex-row sm:items-start sm:justify-between">
          <div className="space-y-2">
            {create.error && <p className="text-sm text-red-600">{create.error.message}</p>}
            {preview.error && <p className="text-sm text-red-600">{preview.error.message}</p>}
            <Button type="submit" disabled={!preview.isCurrent || create.isPending}>
              {create.isPending ? 'Creating...' : 'Create invoice'}
            </Button>
          </div>

          <div className={`w-full max-w-xs ${preview.isCurrent ? '' : 'opacity-50'}`}>
            {preview.data ? (
              <InvoiceTotals invoice={preview.data} />
            ) : (
              <p className="text-sm text-slate-500">Choose a branch, a customer and products to see the totals.</p>
            )}
          </div>
        </div>
      </form>
    </div>
  )
}
