import { ApiError, request } from './client'

export type Role = 'USER' | 'AGENT'

export interface User {
  id: number
  email: string
  displayName: string
  role: Role
}

/** Returns null when nobody is logged in. */
export async function currentUser(): Promise<User | null> {
  try {
    return await request<User>('/api/auth/me')
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) return null
    throw error
  }
}

export async function login(email: string, password: string): Promise<User> {
  await request('/api/auth/login', { method: 'POST', body: new URLSearchParams({ email, password }) })
  return request<User>('/api/auth/me')
}

export function logout(): Promise<void> {
  return request('/api/auth/logout', { method: 'POST' })
}
