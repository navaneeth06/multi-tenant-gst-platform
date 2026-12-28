import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Button from '@/components/ui/Button'
import Field from '@/components/ui/Field'
import SearchSelect from '@/components/ui/SearchSelect'
import Select from '@/components/ui/Select'
import { inputClass } from '@/components/ui/styles'
import { useGstRates, useHsnCodes, useUnits } from '@/features/master/api'
import { useProduct, useSaveProduct, type Product } from './api'

type Values = { name: string; sku: string; price: string; hsnCodeId: string; gstRateId: string; unitId: string }

const emptyProduct: Values = { name: '', sku: '', price: '', hsnCodeId: '', gstRateId: '', unitId: '' }

export function NewProductPage() {
  return (
    <FormPage title="New product">
      <ProductForm />
    </FormPage>
  )
}

export function EditProductPage() {
  const { id = '' } = useParams()
  const product = useProduct(id)

  return (
    <FormPage title="Edit product">
      {product.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {product.error && <p className="text-sm text-red-600">{product.error.message}</p>}
      {product.data && <ProductForm product={product.data} />}
    </FormPage>
  )
}

function FormPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="max-w-2xl space-y-6">
      <Link to="/products" className="text-sm text-slate-600 hover:underline">
        ← Products
      </Link>
      <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
      {children}
    </div>
  )
}

function ProductForm({ product }: { product?: Product }) {
  const navigate = useNavigate()
  const hsnCodes = useHsnCodes()
  const gstRates = useGstRates()
  const units = useUnits()
  const save = useSaveProduct(product?.id)

  const [values, setValues] = useState<Values>(() =>
    product
      ? {
          name: product.name,
          sku: product.sku,
          price: String(product.price),
          hsnCodeId: product.hsnCodeId,
          gstRateId: product.gstRateId,
          unitId: product.unitId,
        }
      : emptyProduct,
  )
  const [active, setActive] = useState(product?.active ?? true)
  const [hsnSearch, setHsnSearch] = useState('')

  function set(field: keyof Values, value: string) {
    setValues((current) => ({ ...current, [field]: value }))
  }

  const term = hsnSearch.trim().toLowerCase()
  const matchingCodes = (hsnCodes.data ?? []).filter(
    (hsn) => hsn.code.includes(term) || hsn.description?.toLowerCase().includes(term),
  )

  function submit(event: FormEvent) {
    event.preventDefault()
    const request = { ...values, price: Number(values.price) }
    save.mutate(product ? { ...request, active } : request, { onSuccess: () => navigate('/products') })
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Name">
          <input value={values.name} onChange={(e) => set('name', e.target.value)} required className={inputClass} />
        </Field>
        <Field label="SKU">
          <input value={values.sku} onChange={(e) => set('sku', e.target.value)} required className={inputClass} />
        </Field>

        <div>
          <span className="text-sm text-slate-700">HSN code</span>
          <div className="mt-1">
            <SearchSelect
              label="HSN code"
              placeholder="Search by code or description"
              selected={hsnCodes.data?.find((hsn) => hsn.id === values.hsnCodeId) ?? null}
              // The HSN code sets the usual GST rate; it can still be changed below.
              onSelect={(hsn) => setValues((current) => ({ ...current, hsnCodeId: hsn.id, gstRateId: hsn.gstRateId }))}
              getKey={(hsn) => hsn.id}
              getLabel={(hsn) => hsn.code}
              getDetail={(hsn) => hsn.description ?? ''}
              search={hsnSearch}
              onSearchChange={setHsnSearch}
              options={matchingCodes.slice(0, 20)}
              total={matchingCodes.length}
              loading={hsnCodes.isFetching}
              error={hsnCodes.error?.message}
            />
          </div>
        </div>
        <Field label="GST rate">
          <Select value={values.gstRateId} onChange={(e) => set('gstRateId', e.target.value)} required>
            <option value="">Select a rate</option>
            {gstRates.data?.map((rate) => (
              <option key={rate.id} value={rate.id}>
                {rate.ratePercent}%
              </option>
            ))}
          </Select>
        </Field>

        <Field label="Price (before GST)">
          <input
            type="number"
            min="0"
            step="0.01"
            value={values.price}
            onChange={(e) => set('price', e.target.value)}
            required
            className={inputClass}
          />
        </Field>
        <Field label="Unit">
          <Select value={values.unitId} onChange={(e) => set('unitId', e.target.value)} required>
            <option value="">Select a unit</option>
            {units.data?.map((unit) => (
              <option key={unit.id} value={unit.id}>
                {unit.name}
              </option>
            ))}
          </Select>
        </Field>
      </div>

      {product && (
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
          Active (inactive products can't be added to new invoices)
        </label>
      )}

      {(gstRates.error ?? units.error) && (
        <p className="text-sm text-red-600">{(gstRates.error ?? units.error)?.message}</p>
      )}
      {save.error && <p className="text-sm text-red-600">{save.error.message}</p>}

      <div className="flex gap-3">
        <Button type="submit" disabled={save.isPending || !values.hsnCodeId}>
          {save.isPending ? 'Saving...' : 'Save'}
        </Button>
        <Link to="/products" className="rounded-md px-3 py-2 text-sm text-slate-600 hover:underline">
          Cancel
        </Link>
      </div>
    </form>
  )
}
