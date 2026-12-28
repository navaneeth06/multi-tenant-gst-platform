import { Link, useNavigate } from 'react-router'
import Pagination from '@/components/ui/Pagination'
import Table, { type Column } from '@/components/ui/Table'
import { buttonClass, inputClass } from '@/components/ui/styles'
import { useAuth } from '@/features/auth/useAuth'
import { useListParams } from '@/lib/useListParams'
import { useCustomers, type Customer } from './api'

export default function CustomersPage() {
  const { can } = useAuth()
  const navigate = useNavigate()
  const { search, page, size, input, setInput, pageHref, changeSize } = useListParams()
  const canEdit = can('customer:edit')

  const customers = useCustomers(search, page, size)
  const data = customers.data

  const columns: Column<Customer>[] = [
    {
      header: 'Name',
      cell: (customer) =>
        canEdit ? (
          <Link to={`/customers/${customer.id}`} className="font-medium text-sky-600 hover:underline">
            {customer.name}
          </Link>
        ) : (
          <span className="font-medium text-slate-900">{customer.name}</span>
        ),
    },
    { header: 'GSTIN', cell: (customer) => customer.gstin },
    { header: 'State', cell: (customer) => customer.stateName },
    { header: 'Phone', cell: (customer) => customer.phone },
    { header: 'Email', cell: (customer) => customer.email },
  ]

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-semibold text-slate-900">Customers</h1>
        {can('customer:add') && (
          <Link to="/customers/new" className={buttonClass()}>
            New customer
          </Link>
        )}
      </div>

      <input
        type="search"
        value={input}
        onChange={(e) => setInput(e.target.value)}
        placeholder="Search by name, email or phone"
        aria-label="Search customers"
        className={`${inputClass} max-w-sm`}
      />

      {customers.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {customers.error && <p className="text-sm text-red-600">{customers.error.message}</p>}
      {data?.totalElements === 0 && (
        <p className="text-sm text-slate-500">{search ? `No customers match "${search}".` : 'No customers yet.'}</p>
      )}

      {data && data.content.length > 0 && (
        <>
          <Table
            columns={columns}
            rows={data.content}
            rowKey={(customer) => customer.id}
            onRowClick={canEdit ? (customer) => navigate(`/customers/${customer.id}`) : undefined}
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
