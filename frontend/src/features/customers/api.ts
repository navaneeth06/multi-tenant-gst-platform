import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api, type Page } from '@/lib/api'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

export type Customer = { id: string; name: string; stateName: string }

export const customerKeys = {
  all: ['customers'] as const,
  search: (search: string) => [...customerKeys.all, 'search', search] as const,
}

export function useCustomerSearch(search: string) {
  const term = useDebouncedValue(search.trim(), 300)
  return useQuery({
    queryKey: customerKeys.search(term),
    queryFn: () => api<Page<Customer>>(`/customers?${new URLSearchParams({ search: term, size: '20' })}`),
    placeholderData: keepPreviousData,
  })
}
