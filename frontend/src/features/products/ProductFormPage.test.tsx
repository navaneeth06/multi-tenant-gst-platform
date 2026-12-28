import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { NewProductPage } from './ProductFormPage'

const responses: Record<string, unknown> = {
  '/api/v1/hsn-codes': [{ id: 'hsn-8471', code: '8471', description: 'Computers', gstRateId: 'rate-18' }],
  '/api/v1/gst-rates/active': [
    { id: 'rate-5', ratePercent: 5 },
    { id: 'rate-18', ratePercent: 18 },
  ],
  '/api/v1/units': [{ id: 'unit-pcs', name: 'Pieces' }],
  '/api/v1/products': { id: 'new-product' },
}

describe('NewProductPage', () => {
  it('takes the GST rate from the chosen HSN code and creates the product', async () => {
    const fetch = vi.fn(
      async (url: string, _init?: RequestInit) => new Response(JSON.stringify({ data: responses[url] })),
    )
    vi.stubGlobal('fetch', fetch)
    render(
      <QueryClientProvider client={new QueryClient()}>
        <MemoryRouter>
          <NewProductPage />
        </MemoryRouter>
      </QueryClientProvider>,
    )

    await userEvent.type(screen.getByLabelText('Name'), 'Laptop')
    await userEvent.type(screen.getByLabelText('SKU'), 'LAP-1')
    await userEvent.click(screen.getByRole('combobox', { name: 'HSN code' }))
    await userEvent.click(await screen.findByRole('option', { name: /8471/ }))
    await userEvent.type(screen.getByLabelText('Price (before GST)'), '45000')
    await screen.findByRole('option', { name: 'Pieces' })
    await userEvent.selectOptions(screen.getByLabelText('Unit'), 'unit-pcs')

    expect(screen.getByLabelText('GST rate')).toHaveValue('rate-18')

    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    const post = fetch.mock.calls.find(([url]) => url === '/api/v1/products')
    expect(JSON.parse(String(post?.[1]?.body))).toEqual({
      name: 'Laptop',
      sku: 'LAP-1',
      price: 45000,
      hsnCodeId: 'hsn-8471',
      gstRateId: 'rate-18',
      unitId: 'unit-pcs',
    })
  })
})
