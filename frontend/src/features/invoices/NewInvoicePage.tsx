import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '@/lib/api'
import { formatMoney } from '@/lib/format'
import InvoiceTotals from './InvoiceTotals'
import type { Customer, Invoice, InvoiceBranch, Product } from './types'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

type Line = { key: string; productId: string; quantity: string }

const newLine = (): Line => ({ key: crypto.randomUUID(), productId: '', quantity: '1' })

const inputClass =
  'w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm focus:border-slate-500 focus:outline-none'

export default function NewInvoicePage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [branchId, setBranchId] = useState('')
  const [customerId, setCustomerId] = useState('')
  const [lines, setLines] = useState([newLine()])
  // Sent with every attempt, so a double click or a retry can't create a second invoice.
  const [idempotencyKey] = useState(() => crypto.randomUUID())

  const branches = useQuery({
    queryKey: ['invoice-branches'],
    queryFn: () => api<InvoiceBranch[]>('/invoices/branches'),
  })
  const customers = useQuery({ queryKey: ['customers'], queryFn: () => api<Customer[]>('/customers') })
  const products = useQuery({
    queryKey: ['products', 'active'],
    queryFn: () => api<Product[]>('/products?activeOnly=true'),
  })

  const items = lines
    .filter((line) => line.productId && Number(line.quantity) > 0)
    .map((line) => ({ productId: line.productId, quantity: Number(line.quantity) }))
  const body = branchId && customerId && items.length > 0 ? JSON.stringify({ branchId, customerId, items }) : null
  const previewBody = useDebouncedValue(body, 300)

  const preview = useQuery({
    queryKey: ['invoice-preview', previewBody],
    queryFn: () => api<Invoice>('/invoices/preview', { method: 'POST', body: previewBody }),
    enabled: previewBody !== null,
    placeholderData: keepPreviousData,
  })

  const create = useMutation({
    mutationFn: () =>
      api<Invoice>('/invoices', { method: 'POST', body, headers: { 'Idempotency-Key': idempotencyKey } }),
    onSuccess: (invoice) => {
      queryClient.invalidateQueries({ queryKey: ['invoices'] })
      navigate(`/invoices/${invoice.id}`, { replace: true })
    },
  })

  function updateLine(key: string, change: Partial<Line>) {
    setLines((current) => current.map((line) => (line.key === key ? { ...line, ...change } : line)))
  }

  const loadError = branches.error ?? customers.error ?? products.error
  const previewIsCurrent = body !== null && previewBody === body && !preview.isFetching

  return (
    <div className="max-w-4xl space-y-6">
      <Link to="/invoices" className="text-sm text-slate-600 hover:underline">
        ← Invoices
      </Link>
      <h1 className="text-xl font-semibold text-slate-900">New invoice</h1>

      {loadError && <p className="text-sm text-red-600">{loadError.message}</p>}

      <form
        onSubmit={(event) => {
          event.preventDefault()
          create.mutate()
        }}
        className="space-y-6"
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <label className="block">
            <span className="text-sm text-slate-700">Branch</span>
            <select
              value={branchId}
              onChange={(e) => setBranchId(e.target.value)}
              required
              className={`mt-1 ${inputClass}`}
            >
              <option value="">Select a branch</option>
              {branches.data?.map((branch) => (
                <option key={branch.id} value={branch.id}>
                  {branch.name} ({branch.gstin})
                </option>
              ))}
            </select>
          </label>

          <label className="block">
            <span className="text-sm text-slate-700">Customer</span>
            <select
              value={customerId}
              onChange={(e) => setCustomerId(e.target.value)}
              required
              className={`mt-1 ${inputClass}`}
            >
              <option value="">Select a customer</option>
              {customers.data?.map((customer) => (
                <option key={customer.id} value={customer.id}>
                  {customer.name} ({customer.stateName})
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="space-y-2">
          <div className="hidden grid-cols-[1fr_7rem_7rem_5rem_2rem] gap-3 text-sm text-slate-500 sm:grid">
            <span>Product</span>
            <span>Quantity</span>
            <span className="text-right">Price</span>
            <span className="text-right">GST</span>
          </div>

          {lines.map((line) => {
            const product = products.data?.find((p) => p.id === line.productId)
            return (
              <div
                key={line.key}
                className="grid grid-cols-[1fr_7rem_2rem] items-center gap-3 sm:grid-cols-[1fr_7rem_9rem_4rem_2rem]"
              >
                <select
                  value={line.productId}
                  onChange={(e) => updateLine(line.key, { productId: e.target.value })}
                  aria-label="Product"
                  className={inputClass}
                >
                  <option value="">Select a product</option>
                  {products.data?.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>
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
                  {product && `${formatMoney(product.price)} / ${product.unitName}`}
                </span>
                <span className="hidden text-right text-sm text-slate-600 sm:block">
                  {product && `${product.gstRatePercent}%`}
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
            )
          })}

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
            <button
              type="submit"
              disabled={!previewIsCurrent || create.isPending}
              className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60"
            >
              {create.isPending ? 'Creating...' : 'Create invoice'}
            </button>
          </div>

          <div className={`w-full max-w-xs ${previewIsCurrent ? '' : 'opacity-50'}`}>
            {preview.data && body ? (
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
