export type InvoiceStatus = 'DRAFT' | 'CONFIRMED' | 'PENDING_IRN' | 'IRN_GENERATED' | 'IRN_FAILED' | 'CANCELLED'

export type InvoiceItem = {
  id: string | null
  productId: string
  productName: string
  quantity: number
  unitPrice: number
  gstRate: number
  lineSubtotal: number
  lineCgst: number
  lineSgst: number
  lineIgst: number
  lineTotal: number
}

export type Invoice = {
  id: string | null
  branchId: string
  branchName: string
  customerId: string
  customerName: string
  invoiceNumber: string | null
  invoiceDate: string | null
  taxType: 'INTRA_STATE' | 'INTER_STATE'
  subtotal: number
  totalCgst: number
  totalSgst: number
  totalIgst: number
  grandTotal: number
  status: InvoiceStatus
  irn: string | null
  items: InvoiceItem[]
  createdAt: string | null
}

export type InvoiceSummary = Pick<
  Invoice,
  'id' | 'branchName' | 'customerName' | 'invoiceNumber' | 'invoiceDate' | 'grandTotal' | 'status'
>

export type InvoiceBranch = { id: string; name: string; gstin: string }
export type Customer = { id: string; name: string; stateName: string }
export type Product = { id: string; name: string; price: number; gstRatePercent: number; unitName: string }
