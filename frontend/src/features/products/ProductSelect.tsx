import { useState } from 'react'
import SearchSelect from '@/components/ui/SearchSelect'
import { useActiveProductSearch, type Product } from './api'

type Props = { value: Product | null; onChange: (product: Product) => void }

export default function ProductSelect({ value, onChange }: Props) {
  const [search, setSearch] = useState('')
  const products = useActiveProductSearch(search)

  return (
    <SearchSelect
      label="Product"
      placeholder="Search by name or SKU"
      selected={value}
      onSelect={onChange}
      getKey={(product) => product.id}
      getLabel={(product) => product.name}
      getDetail={(product) => product.sku}
      search={search}
      onSearchChange={setSearch}
      options={products.data?.content}
      total={products.data?.totalElements}
      loading={products.isFetching}
      error={products.error?.message}
    />
  )
}
