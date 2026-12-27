import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import Table from './Table'

const rows = [{ id: '1', name: 'INV-0001' }]

function renderTable(onRowClick: () => void) {
  render(
    <Table
      columns={[
        { header: 'Number', cell: (row) => <a href={`#${row.id}`}>{row.name}</a> },
        { header: 'Customer', cell: () => 'Asha Traders' },
      ]}
      rows={rows}
      rowKey={(row) => row.id}
      onRowClick={onRowClick}
    />,
  )
}

describe('Table', () => {
  it('reports a click anywhere on the row', async () => {
    const onRowClick = vi.fn()
    renderTable(onRowClick)

    await userEvent.click(screen.getByText('Asha Traders'))

    expect(onRowClick).toHaveBeenCalledWith(rows[0])
  })

  it('leaves clicks on links to the link', async () => {
    const onRowClick = vi.fn()
    renderTable(onRowClick)

    await userEvent.click(screen.getByRole('link', { name: 'INV-0001' }))

    expect(onRowClick).not.toHaveBeenCalled()
  })
})
