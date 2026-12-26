import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { vi } from 'vitest'
import App from './App'

export const uma = { id: 1, email: 'uma@example.com', displayName: 'Uma User', role: 'USER' }
export const amir = { id: 2, email: 'amir@example.com', displayName: 'Amir Agent', role: 'AGENT' }

export type Reply = { status: number; body?: unknown }

/** Answers each "METHOD path" with its queued replies, in order. */
export function mockApi(replies: Record<string, Reply[]>) {
  const fetchMock = vi.fn(async (path: string, init?: RequestInit) => {
    const key = `${init?.method ?? 'GET'} ${path}`
    const reply = replies[key]?.shift()
    if (!reply) throw new Error(`Unexpected request: ${key}`)
    return new Response(reply.body ? JSON.stringify(reply.body) : null, { status: reply.status })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

export function renderAt(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}
