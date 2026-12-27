import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import InvoiceTotals from './InvoiceTotals'
import type { Invoice } from './types'

const invoice: Invoice = {
  id: 'i1',
  branchId: 'b1',
  branchName: 'Bengaluru',
  customerId: 'c1',
  customerName: 'Mysore Stores',
  invoiceNumber: 'INV-2026-0001',
  invoiceDate: '2026-12-27',
  taxType: 'INTRA_STATE',
  subtotal: 9998,
  totalCgst: 899.82,
  totalSgst: 899.82,
  totalIgst: 0,
  grandTotal: 11797.64,
  status: 'PENDING_IRN',
  irn: null,
  items: [],
  createdAt: null,
}

describe('InvoiceTotals', () => {
  it('splits tax into CGST and SGST within a state', () => {
    render(<InvoiceTotals invoice={invoice} />)

    expect(screen.getByText('CGST')).toBeInTheDocument()
    expect(screen.getByText('SGST')).toBeInTheDocument()
    expect(screen.queryByText('IGST')).not.toBeInTheDocument()
    expect(screen.getByText('₹11,797.64')).toBeInTheDocument()
  })

  it('shows only IGST across states', () => {
    render(<InvoiceTotals invoice={{ ...invoice, taxType: 'INTER_STATE', totalIgst: 1799.64 }} />)

    expect(screen.getByText('IGST')).toBeInTheDocument()
    expect(screen.getByText('₹1,799.64')).toBeInTheDocument()
    expect(screen.queryByText('CGST')).not.toBeInTheDocument()
  })
})
