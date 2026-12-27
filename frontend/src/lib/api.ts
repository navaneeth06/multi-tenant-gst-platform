import { useSession, type Session } from './session'

export type Page<T> = {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export class ApiError extends Error {
  status: number

  constructor(message: string, status: number) {
    super(message)
    this.status = status
  }
}

let refreshing: Promise<Session | null> | null = null

// A refresh token works only once, so requests that fail together must share one refresh.
export function refreshSession() {
  refreshing ??= requestNewSession().finally(() => {
    refreshing = null
  })
  return refreshing
}

async function requestNewSession() {
  const { refreshToken, start, end } = useSession.getState()
  if (!refreshToken) {
    return null
  }

  const response = await fetch('/api/v1/auth/refresh', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
  if (!response.ok) {
    end()
    return null
  }

  const session: Session = (await response.json()).data
  start(session)
  return session
}

export async function api<T>(path: string, init: RequestInit = {}, retryOn401 = true): Promise<T> {
  const { accessToken, refreshToken } = useSession.getState()
  const response = await fetch(`/api/v1${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { Authorization: `Bearer ${accessToken}` }),
      ...init.headers,
    },
  })

  if (response.status === 401 && retryOn401 && refreshToken) {
    if (await refreshSession()) {
      return api<T>(path, init, false)
    }
    window.location.replace('/login')
  }

  const body = await response.json().catch(() => null)
  if (!response.ok) {
    throw new ApiError(body?.message ?? 'Something went wrong', response.status)
  }
  return body.data
}
