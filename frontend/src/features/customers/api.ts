import { useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export type Customer = { id: string; name: string; stateName: string }

export const customerKeys = {
  all: ['customers'] as const,
}

export function useCustomers() {
  return useQuery({ queryKey: customerKeys.all, queryFn: () => api<Customer[]>('/customers') })
}
