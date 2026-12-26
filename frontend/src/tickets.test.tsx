import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { act } from 'react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { amir, mockApi, renderAt, uma } from './test-utils'

const created = '2026-12-25T10:00:00Z'
const agents = [
  { id: 2, displayName: 'Amir Agent' },
  { id: 3, displayName: 'Sofia Agent' },
]
const open = {
  id: 7,
  version: 0,
  title: 'Printer broken',
  description: 'It prints blank pages.',
  status: 'OPEN',
  category: null,
  priority: null,
  createdBy: 'Uma User',
  assignedTo: null,
  createdAt: created,
  messages: [],
}
const replied = {
  ...open,
  version: 1,
  status: 'IN_PROGRESS',
  assignedTo: agents[0],
  messages: [{ id: 1, author: 'Amir Agent', body: 'Please add paper.', createdAt: created }],
}

const ok = (body: unknown) => ({ status: 200, body })

function sentBodies(fetchMock: ReturnType<typeof mockApi>, path: string) {
  return fetchMock.mock.calls
    .filter(([url, init]) => url === path && init?.method !== undefined)
    .map(([, init]) => JSON.parse(init!.body as string))
}

const sentBody = (fetchMock: ReturnType<typeof mockApi>, path: string) => sentBodies(fetchMock, path)[0]

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-123'
})

afterEach(() => {
  vi.useRealTimers()
})

test('a user creates a ticket and lands on it', async () => {
  const fetchMock = mockApi({
    'GET /api/auth/me': [ok(uma)],
    'POST /api/tickets': [{ status: 201, body: { id: 7 } }],
    'GET /api/tickets/7': [ok({ ...open, assignedTo: null })],
  })
  renderAt('/tickets/new')
  await userEvent.type(await screen.findByLabelText('Title'), 'Printer broken')
  await userEvent.type(screen.getByLabelText('What is the problem?'), 'It prints blank pages.')
  await userEvent.click(screen.getByRole('button', { name: 'Create ticket' }))

  expect(await screen.findByRole('heading', { name: 'Printer broken' })).toBeInTheDocument()
  expect(screen.getByText('Open')).toBeInTheDocument()
  expect(sentBody(fetchMock, '/api/tickets')).toEqual({
    title: 'Printer broken',
    description: 'It prints blank pages.',
  })
})

test('a user sees their tickets and the reply', async () => {
  mockApi({
    'GET /api/auth/me': [ok(uma)],
    'GET /api/tickets': [ok([{ id: 7, title: 'Printer broken', status: 'IN_PROGRESS', updatedAt: created }])],
    'GET /api/tickets/7': [ok({ ...replied, assignedTo: 'Amir Agent' })],
  })
  renderAt('/tickets')
  await userEvent.click(await screen.findByRole('link', { name: 'Printer broken' }))
  expect(await screen.findByText('Please add paper.')).toBeInTheDocument()
})

test('an agent opens a ticket from the queue, sorts it and assigns it', async () => {
  const fetchMock = mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets?view=ACTIVE': [ok([open])],
    'GET /api/agent/tickets/7': [ok(open)],
    'GET /api/agents': [ok(agents)],
    'PUT /api/agent/tickets/7/triage': [ok({ ...open, version: 1, category: 'HARDWARE' })],
    'PUT /api/agent/tickets/7/assignee': [
      ok({ ...open, version: 2, category: 'HARDWARE', status: 'IN_PROGRESS', assignedTo: agents[1] }),
    ],
  })
  renderAt('/queue')
  await userEvent.click(await screen.findByRole('link', { name: 'Printer broken' }))

  await userEvent.selectOptions(await screen.findByLabelText('Category'), 'Hardware')
  await waitFor(() => expect(screen.getByLabelText('Category')).toHaveValue('HARDWARE'))
  await userEvent.selectOptions(screen.getByLabelText('Assigned to'), 'Sofia Agent')

  expect(await screen.findByText('In progress')).toBeInTheDocument()
  expect(sentBody(fetchMock, '/api/agent/tickets/7/triage')).toEqual({
    version: 0,
    category: 'HARDWARE',
    priority: null,
  })
  expect(sentBody(fetchMock, '/api/agent/tickets/7/assignee')).toEqual({ version: 1, agentId: 3 })
})

test('resolving waits for a category, a priority and a reply', async () => {
  const triaged = { category: 'HARDWARE', priority: 'LOW' }
  mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok({ ...open, assignedTo: agents[0], status: 'IN_PROGRESS' })],
    'GET /api/agents': [ok(agents)],
    'POST /api/agent/tickets/7/replies': [ok(replied)],
    'PUT /api/agent/tickets/7/triage': [
      ok({ ...replied, version: 2, category: 'HARDWARE' }),
      ok({ ...replied, version: 3, ...triaged }),
    ],
  })
  renderAt('/queue/7')
  expect(await screen.findByText('To resolve: set a category, set a priority, reply to the user.')).toBeVisible()

  await userEvent.type(screen.getByLabelText('Reply to Uma User'), 'Please add paper.')
  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }))
  expect(await screen.findByText('To resolve: set a category, set a priority.')).toBeVisible()

  await userEvent.selectOptions(screen.getByLabelText('Category'), 'Hardware')
  expect(await screen.findByText('To resolve: set a priority.')).toBeVisible()
  expect(screen.getByRole('button', { name: 'Resolve ticket' })).toBeDisabled()

  await userEvent.selectOptions(screen.getByLabelText('Priority'), 'Low')
  await waitFor(() => expect(screen.getByRole('button', { name: 'Resolve ticket' })).toBeEnabled())
  expect(screen.queryByText(/^To resolve:/)).not.toBeInTheDocument()
})

test("an agent must take over a colleague's ticket before resolving it", async () => {
  const sofias = { ...replied, category: 'HARDWARE', priority: 'LOW', assignedTo: agents[1] }
  mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok(sofias)],
    'GET /api/agents': [ok(agents)],
    'PUT /api/agent/tickets/7/assignee': [ok({ ...sofias, version: 2, assignedTo: agents[0] })],
  })
  renderAt('/queue/7')
  expect(await screen.findByText('To resolve: assign the ticket to yourself.')).toBeVisible()
  expect(screen.getByRole('button', { name: 'Resolve ticket' })).toBeDisabled()

  await screen.findByRole('option', { name: 'Amir Agent' })
  await userEvent.selectOptions(screen.getByLabelText('Assigned to'), 'Amir Agent')
  await waitFor(() => expect(screen.getByRole('button', { name: 'Resolve ticket' })).toBeEnabled())
})

test('an agent replies and then resolves', async () => {
  const triaged = { category: 'HARDWARE', priority: 'LOW' }
  mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok({ ...open, ...triaged })],
    'GET /api/agents': [ok(agents)],
    'POST /api/agent/tickets/7/replies': [ok({ ...replied, ...triaged })],
    'POST /api/agent/tickets/7/resolve': [ok({ ...replied, ...triaged, version: 2, status: 'RESOLVED' })],
  })
  renderAt('/queue/7')
  expect(await screen.findByRole('button', { name: 'Resolve ticket' })).toBeDisabled()
  await userEvent.type(screen.getByLabelText('Reply to Uma User'), 'Please add paper.')
  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }))

  expect(within(await screen.findByRole('list', { name: 'Replies' })).getByText('Please add paper.')).toBeVisible()
  expect(screen.getByLabelText('Reply to Uma User')).toHaveValue('')

  await userEvent.click(screen.getByRole('button', { name: 'Resolve ticket' }))
  expect(await screen.findByText('Resolved')).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Send reply' })).not.toBeInTheDocument()
})

test('when someone else changed the ticket, the agent sees the new version and keeps their text', async () => {
  mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok(open), ok({ ...replied, assignedTo: agents[1] })],
    'GET /api/agents': [ok(agents)],
    'POST /api/agent/tickets/7/replies': [{ status: 409, body: { detail: 'Someone else changed this ticket.' } }],
  })
  renderAt('/queue/7')
  await userEvent.type(await screen.findByLabelText('Reply to Uma User'), 'My long answer')
  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('Someone else changed this ticket.')
  expect(await screen.findByText('Please add paper.')).toBeInTheDocument()
  expect(screen.getByLabelText('Reply to Uma User')).toHaveValue('My long answer')
})

test('a page refresh does not hide that a colleague changed the ticket while the agent was typing', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true })
  const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
  const changed = { ...open, version: 1, priority: 'HIGH' }
  const fetchMock = mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok(open), ok(changed), ok(changed)],
    'GET /api/agents': [ok(agents)],
    'POST /api/agent/tickets/7/replies': [
      { status: 409, body: { detail: 'Someone else changed this ticket.' } },
      ok({ ...replied, version: 2, priority: 'HIGH' }),
    ],
  })
  renderAt('/queue/7')
  await user.type(await screen.findByLabelText('Reply to Uma User'), 'My answer')

  await act(() => vi.advanceTimersByTimeAsync(10_000))
  await waitFor(() => expect(screen.getByLabelText('Priority')).toHaveValue('HIGH'))
  await user.click(screen.getByRole('button', { name: 'Send reply' }))

  // The reply names the version the agent had read, so the server can refuse it.
  expect(sentBodies(fetchMock, '/api/agent/tickets/7/replies')).toEqual([{ version: 0, body: 'My answer' }])
  expect(await screen.findByRole('alert')).toHaveTextContent('Someone else changed this ticket.')
  expect(screen.getByLabelText('Reply to Uma User')).toHaveValue('My answer')

  // After the warning, the agent can check the ticket and send the same text.
  await user.click(screen.getByRole('button', { name: 'Send reply' }))
  await waitFor(() => expect(screen.getByLabelText('Reply to Uma User')).toHaveValue(''))
  expect(sentBodies(fetchMock, '/api/agent/tickets/7/replies')[1]).toEqual({ version: 1, body: 'My answer' })
})

test("an agent's own changes while typing do not cause a warning", async () => {
  const fetchMock = mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok(open)],
    'GET /api/agents': [ok(agents)],
    'PUT /api/agent/tickets/7/triage': [ok({ ...open, version: 1, priority: 'HIGH' })],
    'POST /api/agent/tickets/7/replies': [ok({ ...replied, version: 2, priority: 'HIGH' })],
  })
  renderAt('/queue/7')
  await userEvent.type(await screen.findByLabelText('Reply to Uma User'), 'My answer')
  await userEvent.selectOptions(screen.getByLabelText('Priority'), 'High')
  await waitFor(() => expect(screen.getByLabelText('Priority')).toHaveValue('HIGH'))
  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }))

  await waitFor(() => expect(screen.getByLabelText('Reply to Uma User')).toHaveValue(''))
  expect(sentBody(fetchMock, '/api/agent/tickets/7/replies').version).toBe(1)
})
