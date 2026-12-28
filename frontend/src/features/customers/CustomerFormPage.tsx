import { useState, type FormEvent, type ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import Button from '@/components/ui/Button'
import Field from '@/components/ui/Field'
import Select from '@/components/ui/Select'
import { inputClass } from '@/components/ui/styles'
import { useStates } from '@/features/master/api'
import { useCustomer, useSaveCustomer, type Customer, type CustomerRequest } from './api'

const emptyCustomer: CustomerRequest = { name: '', gstin: '', phone: '', email: '', address: '', stateId: '' }

export function NewCustomerPage() {
  return (
    <FormPage title="New customer">
      <CustomerForm />
    </FormPage>
  )
}

export function EditCustomerPage() {
  const { id = '' } = useParams()
  const customer = useCustomer(id)

  return (
    <FormPage title="Edit customer">
      {customer.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {customer.error && <p className="text-sm text-red-600">{customer.error.message}</p>}
      {customer.data && <CustomerForm customer={customer.data} />}
    </FormPage>
  )
}

function FormPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="max-w-2xl space-y-6">
      <Link to="/customers" className="text-sm text-slate-600 hover:underline">
        ← Customers
      </Link>
      <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
      {children}
    </div>
  )
}

function CustomerForm({ customer }: { customer?: Customer }) {
  const navigate = useNavigate()
  const states = useStates()
  const save = useSaveCustomer(customer?.id)
  const [values, setValues] = useState<CustomerRequest>(() =>
    customer
      ? {
          name: customer.name,
          gstin: customer.gstin ?? '',
          phone: customer.phone ?? '',
          email: customer.email ?? '',
          address: customer.address ?? '',
          stateId: customer.stateId,
        }
      : emptyCustomer,
  )

  function set(field: keyof CustomerRequest, value: string) {
    setValues((current) => ({ ...current, [field]: value }))
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    save.mutate({ ...values, gstin: values.gstin.toUpperCase() }, { onSuccess: () => navigate('/customers') })
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <Field label="Name">
        <input value={values.name} onChange={(e) => set('name', e.target.value)} required className={inputClass} />
      </Field>

      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="State">
          <Select value={values.stateId} onChange={(e) => set('stateId', e.target.value)} required>
            <option value="">Select a state</option>
            {states.data?.map((state) => (
              <option key={state.id} value={state.id}>
                {state.name}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="GSTIN (optional)">
          <input value={values.gstin} onChange={(e) => set('gstin', e.target.value)} className={inputClass} />
        </Field>
        <Field label="Phone (optional)">
          <input value={values.phone} onChange={(e) => set('phone', e.target.value)} className={inputClass} />
        </Field>
        <Field label="Email (optional)">
          <input
            type="email"
            value={values.email}
            onChange={(e) => set('email', e.target.value)}
            className={inputClass}
          />
        </Field>
      </div>

      <Field label="Address (optional)">
        <textarea
          value={values.address}
          onChange={(e) => set('address', e.target.value)}
          rows={3}
          className={inputClass}
        />
      </Field>

      {states.error && <p className="text-sm text-red-600">{states.error.message}</p>}
      {save.error && <p className="text-sm text-red-600">{save.error.message}</p>}

      <div className="flex gap-3">
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? 'Saving...' : 'Save'}
        </Button>
        <Link to="/customers" className="rounded-md px-3 py-2 text-sm text-slate-600 hover:underline">
          Cancel
        </Link>
      </div>
    </form>
  )
}
