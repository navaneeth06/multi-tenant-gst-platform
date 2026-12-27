import { describe, expect, it, vi } from 'vitest'
import { api, ApiError } from './api'
import { useSession, type User } from './session'

const user: User = { id: 'u1', name: 'Asha', email: 'asha@abc.test', tenantId: 't1', tenantName: 'ABC Traders' }

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

describe('api', () => {
  it('refreshes once when several requests get 401 together', async () => {
    let refreshes = 0
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url: string, init: RequestInit) => {
        if (url.endsWith('/auth/refresh')) {
          refreshes++
          return json(200, { data: { accessToken: 'new', refreshToken: 'next', user, permissions: [] } })
        }
        const authorized = new Headers(init.headers).get('Authorization') === 'Bearer new'
        return authorized ? json(200, { data: 'ok' }) : json(401, { message: 'Expired' })
      }),
    )
    useSession.getState().start({ accessToken: 'old', refreshToken: 'first', user, permissions: [] })

    const results = await Promise.all([api('/a'), api('/b'), api('/c')])

    expect(results).toEqual(['ok', 'ok', 'ok'])
    expect(refreshes).toBe(1)
    expect(useSession.getState().refreshToken).toBe('next')
  })

  it('throws the message the server sent', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => json(409, { message: 'Email already in use' })),
    )

    const request = api('/users', { method: 'POST' })

    await expect(request).rejects.toEqual(new ApiError('Email already in use', 409))
  })
})
