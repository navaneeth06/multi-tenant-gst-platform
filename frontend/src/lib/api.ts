export type User = {
  id: string
  name: string
  email: string
  tenantId: string | null
  tenantName: string | null
}

export type Session = {
  accessToken: string
  refreshToken: string
  user: User
  permissions: string[]
}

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

const REFRESH_TOKEN_KEY = 'refreshToken'

let accessToken: string | null = null
let refreshing: Promise<Session | null> | null = null

export function saveSession(session: Session) {
  accessToken = session.accessToken
  localStorage.setItem(REFRESH_TOKEN_KEY, session.refreshToken)
}

export function clearSession() {
  accessToken = null
  localStorage.removeItem(REFRESH_TOKEN_KEY)
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_TOKEN_KEY)
}

// A refresh token works only once, so requests that fail together must share one refresh.
export function refreshSession() {
  refreshing ??= requestNewSession().finally(() => {
    refreshing = null
  })
  return refreshing
}

async function requestNewSession() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    return null
  }

  const response = await fetch('/api/v1/auth/refresh', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
  if (!response.ok) {
    clearSession()
    return null
  }

  const session: Session = (await response.json()).data
  saveSession(session)
  return session
}

export async function api<T>(path: string, init: RequestInit = {}, retryOn401 = true): Promise<T> {
  const response = await fetch(`/api/v1${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(accessToken && { Authorization: `Bearer ${accessToken}` }),
      ...init.headers,
    },
  })

  if (response.status === 401 && retryOn401 && getRefreshToken()) {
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
