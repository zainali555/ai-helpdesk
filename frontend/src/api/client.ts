export const SESSION_EXPIRED = 'session-expired'

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, detail?: string) {
    super(detail ?? 'The server is not responding. Try again shortly.')
    this.status = status
  }
}

function csrfToken(): string {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
  return match ? decodeURIComponent(match[1]) : ''
}

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.method && init.method !== 'GET') {
    // Logging out deletes the CSRF cookie. Any GET makes the server send a new one.
    if (!csrfToken()) await fetch('/api/auth/me')
    headers.set('X-XSRF-TOKEN', csrfToken())
  }

  const response = await fetch(path, { ...init, headers })
  if (response.status === 401 && !path.startsWith('/api/auth/')) {
    window.dispatchEvent(new Event(SESSION_EXPIRED))
  }

  const text = await response.text()
  if (!response.ok) throw new ApiError(response.status, errorDetail(text))
  return (text ? JSON.parse(text) : undefined) as T
}

export function sendJson<T>(method: 'POST' | 'PUT', path: string, body: unknown): Promise<T> {
  return request<T>(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}

/** Our API explains errors as {"detail": "..."}. A proxy or a crash may send anything. */
function errorDetail(text: string): string | undefined {
  try {
    return JSON.parse(text).detail
  } catch {
    return undefined
  }
}

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : 'The server is not responding. Try again shortly.'
}
