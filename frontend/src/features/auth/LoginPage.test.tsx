import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import LoginPage from './LoginPage'

describe('LoginPage', () => {
  it('shows the server error and keeps the email', async () => {
    const response = new Response(JSON.stringify({ message: 'Invalid email or password' }), { status: 401 })
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => response),
    )
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>,
    )

    await userEvent.type(screen.getByLabelText('Email'), 'asha@abc.test')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-password')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByText('Invalid email or password')).toBeInTheDocument()
    expect(screen.getByLabelText('Email')).toHaveValue('asha@abc.test')
  })

  it('signs in with the demo account', async () => {
    const fetch = vi.fn(
      async () => new Response(JSON.stringify({ message: 'Invalid email or password' }), { status: 401 }),
    )
    vi.stubGlobal('fetch', fetch)
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Use demo account' }))

    const [, init] = fetch.mock.calls[0] as unknown as [string, RequestInit]
    expect(JSON.parse(String(init.body))).toEqual({ email: 'demo@example.com', password: 'Demo@1234' })
  })
})
