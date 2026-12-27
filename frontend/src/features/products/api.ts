import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api, type Page } from '@/lib/api'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

export type Product = {
  id: string
  name: string
  sku: string
  price: number
  gstRatePercent: number
  unitName: string
}

export const productKeys = {
  all: ['products'] as const,
  activeSearch: (search: string) => [...productKeys.all, 'active', search] as const,
}

export function useActiveProductSearch(search: string) {
  const term = useDebouncedValue(search.trim(), 300)
  return useQuery({
    queryKey: productKeys.activeSearch(term),
    queryFn: () =>
      api<Page<Product>>(`/products?${new URLSearchParams({ search: term, activeOnly: 'true', size: '20' })}`),
    placeholderData: keepPreviousData,
  })
}
