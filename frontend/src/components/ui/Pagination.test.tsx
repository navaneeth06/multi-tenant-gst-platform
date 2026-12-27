import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import Pagination from './Pagination'

function renderPagination(onSizeChange = vi.fn()) {
  render(
    <MemoryRouter>
      <Pagination
        page={1}
        size={20}
        totalPages={13}
        totalElements={245}
        shownOnPage={20}
        pageHref={(page) => `?page=${page}`}
        onSizeChange={onSizeChange}
      />
    </MemoryRouter>,
  )
}

describe('Pagination', () => {
  it('links straight to other pages and marks the current one', () => {
    renderPagination()

    expect(screen.getByText('1–20 of 245')).toBeInTheDocument()
    expect(screen.getByText('1')).toHaveAttribute('aria-current', 'page')
    expect(screen.getByRole('link', { name: '4' })).toHaveAttribute('href', '/?page=4')
    expect(screen.getByRole('link', { name: '13' })).toHaveAttribute('href', '/?page=13')
  })

  it('reports a new page size', async () => {
    const onSizeChange = vi.fn()
    renderPagination(onSizeChange)

    await userEvent.selectOptions(screen.getByLabelText('Rows per page'), '50')

    expect(onSizeChange).toHaveBeenCalledWith(50)
  })
})
