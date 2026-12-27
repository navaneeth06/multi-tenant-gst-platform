import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { describe, expect, it } from 'vitest'
import { withAuth } from '@/test/auth'
import RequirePermission from './RequirePermission'

function renderGuarded(permissions: string[]) {
  const page = (
    <MemoryRouter>
      <Routes>
        <Route element={<RequirePermission permission="invoice:add" />}>
          <Route index element={<p>New invoice form</p>} />
        </Route>
      </Routes>
    </MemoryRouter>
  )
  render(withAuth(page, { can: (permission) => permissions.includes(permission) }))
}

describe('RequirePermission', () => {
  it('shows the page with the permission', () => {
    renderGuarded(['invoice:add'])

    expect(screen.getByText('New invoice form')).toBeInTheDocument()
  })

  it('blocks the page without it', () => {
    renderGuarded(['invoice:view'])

    expect(screen.queryByText('New invoice form')).not.toBeInTheDocument()
    expect(screen.getByText("You don't have access to this page.")).toBeInTheDocument()
  })
})
