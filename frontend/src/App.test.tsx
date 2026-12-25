import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, expect, test, vi } from 'vitest'
import { login } from './api/auth'
import App from './App'

const uma = { id: 1, email: 'uma@example.com', displayName: 'Uma User', role: 'USER' }
const amir = { id: 2, email: 'amir@example.com', displayName: 'Amir Agent', role: 'AGENT' }

type Reply = { status: number; body?: unknown }

/** Answers each "METHOD path" with its queued replies, in order. */
function mockApi(replies: Record<string, Reply[]>) {
  const fetchMock = vi.fn(async (path: string, init?: RequestInit) => {
    const key = `${init?.method ?? 'GET'} ${path}`
    const reply = replies[key]?.shift()
    if (!reply) throw new Error(`Unexpected request: ${key}`)
    return new Response(reply.body ? JSON.stringify(reply.body) : null, { status: reply.status })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function renderAt(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}

async function submitLogin() {
  await userEvent.type(await screen.findByLabelText('Email'), 'uma@example.com')
  await userEvent.type(screen.getByLabelText('Password'), 'secret')
  await userEvent.click(screen.getByRole('button', { name: 'Log in' }))
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-123'
})

test('logs a user in, sending the CSRF token, and shows their tickets page', async () => {
  const fetchMock = mockApi({
    'GET /api/auth/me': [{ status: 401 }, { status: 200, body: uma }],
    'POST /api/auth/login': [{ status: 204 }],
  })
  renderAt('/')
  await submitLogin()

  expect(await screen.findByRole('heading', { name: 'My tickets' })).toBeInTheDocument()
  const loginCall = fetchMock.mock.calls.find(([path]) => path === '/api/auth/login')!
  expect(new Headers(loginCall[1]?.headers).get('X-XSRF-TOKEN')).toBe('token-123')
})

test('shows an error when the password is wrong', async () => {
  mockApi({
    'GET /api/auth/me': [{ status: 401 }],
    'POST /api/auth/login': [{ status: 401 }],
  })
  renderAt('/')
  await submitLogin()

  expect(await screen.findByRole('alert')).toHaveTextContent('Email or password is incorrect.')
})

test('says so when the server is down, instead of blaming the password', async () => {
  mockApi({
    'GET /api/auth/me': [{ status: 401 }],
    'POST /api/auth/login': [{ status: 502 }],
  })
  renderAt('/')
  await submitLogin()

  expect(await screen.findByRole('alert')).toHaveTextContent('The server is not responding.')
})

test('sends agents to the queue', async () => {
  mockApi({ 'GET /api/auth/me': [{ status: 200, body: amir }] })
  renderAt('/')
  expect(await screen.findByRole('heading', { name: 'Ticket queue' })).toBeInTheDocument()
})

test('keeps users out of the agent queue', async () => {
  mockApi({ 'GET /api/auth/me': [{ status: 200, body: uma }] })
  renderAt('/queue')
  expect(await screen.findByRole('heading', { name: 'My tickets' })).toBeInTheDocument()
})

test('logging out returns to the login form', async () => {
  mockApi({
    'GET /api/auth/me': [{ status: 200, body: uma }],
    'POST /api/auth/logout': [{ status: 204 }],
  })
  renderAt('/')
  await userEvent.click(await screen.findByRole('button', { name: 'Log out' }))
  expect(await screen.findByLabelText('Email')).toBeInTheDocument()
})

test('fetches a new CSRF token when logout has removed the old one', async () => {
  document.cookie = 'XSRF-TOKEN=; max-age=0'
  const sent: (string | null)[] = []
  vi.stubGlobal('fetch', async (path: string, init?: RequestInit) => {
    if (path === '/api/auth/login') {
      sent.push(new Headers(init?.headers).get('X-XSRF-TOKEN'))
      return new Response(null, { status: 204 })
    }
    document.cookie = 'XSRF-TOKEN=fresh-token'
    return new Response(null, { status: 401 })
  })

  await login('uma@example.com', 'secret').catch(() => {})
  expect(sent).toEqual(['fresh-token'])
})
