import { useState } from 'react'
import SearchSelect from '@/components/ui/SearchSelect'
import { useCustomerSearch, type Customer } from './api'

type Props = { value: Customer | null; onChange: (customer: Customer) => void }

export default function CustomerSelect({ value, onChange }: Props) {
  const [search, setSearch] = useState('')
  const customers = useCustomerSearch(search)

  return (
    <SearchSelect
      label="Customer"
      placeholder="Search by name, email or phone"
      selected={value}
      onSelect={onChange}
      getKey={(customer) => customer.id}
      getLabel={(customer) => customer.name}
      getDetail={(customer) => customer.stateName}
      search={search}
      onSearchChange={setSearch}
      options={customers.data?.content}
      total={customers.data?.totalElements}
      loading={customers.isFetching}
      error={customers.error?.message}
    />
  )
}
