import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, type Page } from '@/lib/api'
import { useDebouncedValue } from '@/lib/useDebouncedValue'
import type { Invoice, InvoiceBranch, InvoiceRequest, InvoiceSummary } from './types'

export const invoiceKeys = {
  all: ['invoices'] as const,
  list: (search: string, page: number, size: number) => [...invoiceKeys.all, 'list', { search, page, size }] as const,
  detail: (id: string) => [...invoiceKeys.all, 'detail', id] as const,
  branches: ['invoice-branches'] as const,
  preview: (body: string | null) => ['invoice-preview', body] as const,
}

export function useInvoices(search: string, page: number, size: number) {
  const query = new URLSearchParams({ page: String(page - 1), size: String(size) })
  if (search) {
    query.set('search', search)
  }
  return useQuery({
    queryKey: invoiceKeys.list(search, page, size),
    queryFn: () => api<Page<InvoiceSummary>>(`/invoices?${query}`),
    placeholderData: keepPreviousData,
  })
}

export function useInvoice(id: string) {
  return useQuery({
    queryKey: invoiceKeys.detail(id),
    queryFn: () => api<Invoice>(`/invoices/${id}`),
    // The outbox worker registers new invoices in the background.
    refetchInterval: (query) => (query.state.data?.status === 'PENDING_IRN' ? 3000 : false),
  })
}

export function useInvoiceBranches() {
  return useQuery({ queryKey: invoiceKeys.branches, queryFn: () => api<InvoiceBranch[]>('/invoices/branches') })
}

export function useInvoicePreview(request: InvoiceRequest | null) {
  // Compared as text: a new request object is built on every render.
  const body = request && JSON.stringify(request)
  const debouncedBody = useDebouncedValue(body, 300)

  const preview = useQuery({
    queryKey: invoiceKeys.preview(debouncedBody),
    queryFn: () => api<Invoice>('/invoices/preview', { method: 'POST', body: debouncedBody }),
    enabled: debouncedBody !== null,
    placeholderData: keepPreviousData,
  })

  const isCurrent = body !== null && body === debouncedBody && !preview.isFetching
  return { ...preview, data: body ? preview.data : undefined, isCurrent }
}

export function useCreateInvoice(idempotencyKey: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (request: InvoiceRequest) =>
      api<Invoice>('/invoices', {
        method: 'POST',
        body: JSON.stringify(request),
        headers: { 'Idempotency-Key': idempotencyKey },
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: invoiceKeys.all }),
  })
}
