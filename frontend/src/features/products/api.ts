import { useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export type Product = { id: string; name: string; price: number; gstRatePercent: number; unitName: string }

export const productKeys = {
  all: ['products'] as const,
  active: ['products', 'active'] as const,
}

export function useActiveProducts() {
  return useQuery({ queryKey: productKeys.active, queryFn: () => api<Product[]>('/products?activeOnly=true') })
}
