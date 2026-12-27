import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { ApiError } from '@/lib/api'
import { withAuth } from '@/test/auth'
import LoginPage from './LoginPage'

describe('LoginPage', () => {
  it('shows the server error and keeps the email', async () => {
    const login = async () => {
      throw new ApiError('Invalid email or password', 401)
    }
    render(<MemoryRouter>{withAuth(<LoginPage />, { user: null, login })}</MemoryRouter>)

    await userEvent.type(screen.getByLabelText('Email'), 'asha@abc.test')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-password')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByText('Invalid email or password')).toBeInTheDocument()
    expect(screen.getByLabelText('Email')).toHaveValue('asha@abc.test')
  })
})
