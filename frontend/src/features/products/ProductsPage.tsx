import { Link, useNavigate } from 'react-router'
import Pagination from '@/components/ui/Pagination'
import Table, { type Column } from '@/components/ui/Table'
import { buttonClass, inputClass } from '@/components/ui/styles'
import { useAuth } from '@/features/auth/useAuth'
import { formatMoney } from '@/lib/format'
import { useListParams } from '@/lib/useListParams'
import { useProducts, type Product } from './api'

export default function ProductsPage() {
  const { can } = useAuth()
  const navigate = useNavigate()
  const { search, page, size, input, setInput, pageHref, changeSize } = useListParams()
  const canEdit = can('product:edit')

  const products = useProducts(search, page, size)
  const data = products.data

  const columns: Column<Product>[] = [
    {
      header: 'Name',
      cell: (product) =>
        canEdit ? (
          <Link to={`/products/${product.id}`} className="font-medium text-sky-600 hover:underline">
            {product.name}
          </Link>
        ) : (
          <span className="font-medium text-slate-900">{product.name}</span>
        ),
    },
    { header: 'SKU', cell: (product) => product.sku },
    { header: 'HSN', cell: (product) => product.hsnCode },
    { header: 'GST', cell: (product) => `${product.gstRatePercent}%`, align: 'right' },
    { header: 'Price', cell: (product) => `${formatMoney(product.price)} / ${product.unitName}`, align: 'right' },
    {
      header: 'Status',
      cell: (product) => (
        <span
          className={`rounded-full px-2 py-0.5 text-xs font-medium ${
            product.active ? 'bg-green-50 text-green-700' : 'bg-slate-100 text-slate-600'
          }`}
        >
          {product.active ? 'Active' : 'Inactive'}
        </span>
      ),
    },
  ]

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-semibold text-slate-900">Products</h1>
        {can('product:add') && (
          <Link to="/products/new" className={buttonClass()}>
            New product
          </Link>
        )}
      </div>

      <input
        type="search"
        value={input}
        onChange={(e) => setInput(e.target.value)}
        placeholder="Search by name or SKU"
        aria-label="Search products"
        className={`${inputClass} max-w-sm`}
      />

      {products.isPending && <p className="text-sm text-slate-500">Loading...</p>}
      {products.error && <p className="text-sm text-red-600">{products.error.message}</p>}
      {data?.totalElements === 0 && (
        <p className="text-sm text-slate-500">{search ? `No products match "${search}".` : 'No products yet.'}</p>
      )}

      {data && data.content.length > 0 && (
        <>
          <Table
            columns={columns}
            rows={data.content}
            rowKey={(product) => product.id}
            onRowClick={canEdit ? (product) => navigate(`/products/${product.id}`) : undefined}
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
