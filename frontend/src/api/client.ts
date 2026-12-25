export class ApiError extends Error {
  readonly status: number

  constructor(status: number) {
    super(`Request failed with status ${status}`)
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
  if (!response.ok) throw new ApiError(response.status)

  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}
