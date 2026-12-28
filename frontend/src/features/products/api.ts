import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type Page } from '@/lib/api'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

export type Product = {
  id: string
  name: string
  sku: string
  price: number
  hsnCodeId: string
  hsnCode: string
  gstRateId: string
  gstRatePercent: number
  unitId: string
  unitName: string
  active: boolean
}

export type ProductRequest = {
  name: string
  sku: string
  price: number
  hsnCodeId: string
  gstRateId: string
  unitId: string
  active?: boolean
}

export const productKeys = {
  all: ['products'] as const,
  list: (search: string, page: number, size: number) => [...productKeys.all, 'list', { search, page, size }] as const,
  activeSearch: (search: string) => [...productKeys.all, 'active', search] as const,
  detail: (id: string) => [...productKeys.all, 'detail', id] as const,
}

export function useProducts(search: string, page: number, size: number) {
  return useQuery({
    queryKey: productKeys.list(search, page, size),
    queryFn: () =>
      api<Page<Product>>(`/products?${new URLSearchParams({ search, page: String(page - 1), size: String(size) })}`),
    placeholderData: keepPreviousData,
  })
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

export function useProduct(id: string) {
  return useQuery({ queryKey: productKeys.detail(id), queryFn: () => api<Product>(`/products/${id}`) })
}

export function useSaveProduct(id?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (request: ProductRequest) =>
      api<Product>(id ? `/products/${id}` : '/products', {
        method: id ? 'PATCH' : 'POST',
        body: JSON.stringify(request),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: productKeys.all }),
  })
}
