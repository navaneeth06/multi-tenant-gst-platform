import { describe, expect, it } from 'vitest'
import { useSession } from './session'

const user = { id: 'u1', name: 'Asha', email: 'asha@abc.test', tenantId: 't1', tenantName: 'ABC Traders' }

function savedState() {
  return JSON.parse(localStorage.getItem('session') ?? '{}').state
}

describe('session', () => {
  it('saves only the refresh token in the browser', () => {
    useSession.getState().start({ accessToken: 'access', refreshToken: 'refresh', user, permissions: ['invoice:view'] })

    expect(savedState()).toEqual({ refreshToken: 'refresh' })
  })

  it('forgets everything when the session ends', () => {
    useSession.getState().start({ accessToken: 'access', refreshToken: 'refresh', user, permissions: ['invoice:view'] })

    useSession.getState().end()

    expect(useSession.getState()).toMatchObject({ accessToken: null, refreshToken: null, user: null, permissions: [] })
    expect(savedState()).toEqual({ refreshToken: null })
  })
})
