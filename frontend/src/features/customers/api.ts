import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type Page } from '@/lib/api'
import { useDebouncedValue } from '@/lib/useDebouncedValue'

export type Customer = {
  id: string
  name: string
  gstin: string | null
  phone: string | null
  email: string | null
  address: string | null
  stateId: string
  stateName: string
}

// Empty optional fields are sent as "", which the API stores as none.
export type CustomerRequest = {
  name: string
  gstin: string
  phone: string
  email: string
  address: string
  stateId: string
}

export const customerKeys = {
  all: ['customers'] as const,
  list: (search: string, page: number, size: number) => [...customerKeys.all, 'list', { search, page, size }] as const,
  search: (search: string) => [...customerKeys.all, 'search', search] as const,
  detail: (id: string) => [...customerKeys.all, 'detail', id] as const,
}

function customersUrl(search: string, page: number, size: number) {
  return `/customers?${new URLSearchParams({ search, page: String(page), size: String(size) })}`
}

export function useCustomers(search: string, page: number, size: number) {
  return useQuery({
    queryKey: customerKeys.list(search, page, size),
    queryFn: () => api<Page<Customer>>(customersUrl(search, page - 1, size)),
    placeholderData: keepPreviousData,
  })
}

export function useCustomerSearch(search: string) {
  const term = useDebouncedValue(search.trim(), 300)
  return useQuery({
    queryKey: customerKeys.search(term),
    queryFn: () => api<Page<Customer>>(customersUrl(term, 0, 20)),
    placeholderData: keepPreviousData,
  })
}

export function useCustomer(id: string) {
  return useQuery({ queryKey: customerKeys.detail(id), queryFn: () => api<Customer>(`/customers/${id}`) })
}

export function useSaveCustomer(id?: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (request: CustomerRequest) =>
      api<Customer>(id ? `/customers/${id}` : '/customers', {
        method: id ? 'PATCH' : 'POST',
        body: JSON.stringify(request),
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: customerKeys.all }),
  })
}
