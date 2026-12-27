import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, expect, test } from 'vitest'
import { amir, mockApi, renderAt } from './test-utils'

const agents = [{ id: 2, displayName: 'Amir Agent' }]
const ticket = {
  id: 7,
  version: 0,
  title: 'Laptop stolen',
  description: 'My laptop was stolen on the train.',
  status: 'OPEN',
  category: null,
  priority: null,
  createdBy: 'Uma User',
  assignedTo: null,
  createdAt: '2026-12-26T10:00:00Z',
  messages: [],
}
const draft = 'Report it to the police. We are investigating.'
const ready = {
  id: 40,
  status: 'READY',
  category: 'HARDWARE',
  priority: 'URGENT',
  draft,
  draftUse: null,
  model: 'llama3.2',
  sources: [
    { sourceType: 'ARTICLE', sourceId: 6, title: 'Lost or stolen laptop', content: 'Call 555 first.', score: 0.7 },
    { sourceType: 'TICKET', sourceId: 3, title: 'Phone lost', content: 'Problem: gone\nAnswer: locked', score: 0.65 },
  ],
}

const ok = (body: unknown) => ({ status: 200, body })
const answer = (suggestion: unknown, enabled = true) => ok({ enabled, suggestion })

function open(replies: Parameters<typeof mockApi>[0], shown: object = ticket) {
  const fetchMock = mockApi({
    'GET /api/auth/me': [ok(amir)],
    'GET /api/agent/tickets/7': [ok(shown)],
    'GET /api/agents': [ok(agents)],
    ...replies,
  })
  renderAt('/queue/7')
  return fetchMock
}

const sent = (fetchMock: ReturnType<typeof mockApi>, path: string) =>
  fetchMock.mock.calls
    .filter(([url, init]) => url === path && init?.method !== undefined)
    .map(([, init]) => JSON.parse(init!.body as string))

const panel = () => screen.findByRole('region', { name: 'AI suggestion' })
const replyBox = () => screen.getByLabelText('Reply to Uma User')

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-123'
})

test('the draft is labelled as AI, next to the full sources and the reminder', async () => {
  open({ 'GET /api/agent/tickets/7/suggestion': [answer(ready)] })
  const shown = within(await panel())

  expect(shown.getByRole('heading', { name: 'AI suggestion' })).toBeVisible()
  expect(shown.getByRole('heading', { name: 'AI draft, not sent' })).toBeVisible()
  expect(shown.getByText('Call 555 first.')).toBeVisible()
  expect(shown.getByText(/Answer: locked/)).toBeVisible()
  expect(shown.getByRole('link', { name: 'Earlier ticket' })).toHaveAttribute('href', '/queue/3')
  expect(shown.getByRole('note')).toHaveTextContent(/urgent step.*missing/)
  expect(shown.getByRole('note')).toHaveTextContent('we are investigating')
  expect(shown.getByRole('note')).toHaveTextContent('repeat details or actions from an earlier ticket')
  expect(shown.getByText(/another user's problem/)).toBeVisible()
  expect(replyBox()).toHaveValue('')
})

test('without an earlier ticket among the sources, the reminder does not mention one', async () => {
  open({ 'GET /api/agent/tickets/7/suggestion': [answer({ ...ready, sources: ready.sources.slice(0, 1) })] })
  expect(within(await panel()).getByRole('note')).not.toHaveTextContent('earlier ticket')
})

test('an agent copies the draft, edits it and sends it', async () => {
  const fetchMock = open({
    'GET /api/agent/tickets/7/suggestion': [answer(ready), answer({ ...ready, draftUse: 'SENT_EDITED' })],
    'POST /api/agent/tickets/7/replies': [ok({ ...ticket, version: 1, status: 'IN_PROGRESS', assignedTo: agents[0] })],
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Copy draft to reply' }))
  expect(replyBox()).toHaveValue(draft)
  expect(sent(fetchMock, '/api/agent/tickets/7/replies')).toEqual([])

  await userEvent.type(replyBox(), ' Call 555.')
  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }))

  expect(await screen.findByText('An agent sent this draft after editing it.')).toBeVisible()
  expect(screen.queryByRole('button', { name: 'Copy draft to reply' })).not.toBeInTheDocument()
  expect(sent(fetchMock, '/api/agent/tickets/7/replies')).toEqual([
    { version: 0, body: `${draft} Call 555.`, suggestionId: 40 },
  ])
})

test("the draft never replaces the agent's own text, and own text is not recorded as a draft", async () => {
  const fetchMock = open({
    'GET /api/agent/tickets/7/suggestion': [answer(ready)],
    'POST /api/agent/tickets/7/replies': [ok({ ...ticket, version: 1 })],
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Copy draft to reply' }))
  await userEvent.clear(replyBox())
  await userEvent.type(replyBox(), 'My own words')
  expect(screen.getByRole('button', { name: 'Copy draft to reply' })).toBeDisabled()

  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }))
  await waitFor(() => expect(replyBox()).toHaveValue(''))
  expect(sent(fetchMock, '/api/agent/tickets/7/replies')).toEqual([{ version: 0, body: 'My own words' }])
})

test('an agent accepts the category and priority', async () => {
  const fetchMock = open({
    'GET /api/agent/tickets/7/suggestion': [answer(ready)],
    'PUT /api/agent/tickets/7/triage': [ok({ ...ticket, version: 1, category: 'HARDWARE', priority: 'URGENT' })],
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Use category and priority' }))

  expect(await screen.findByRole('button', { name: 'Same as the ticket' })).toBeDisabled()
  expect(screen.getByLabelText('Priority')).toHaveValue('URGENT')
  expect(sent(fetchMock, '/api/agent/tickets/7/triage')).toEqual([
    { version: 0, category: 'HARDWARE', priority: 'URGENT' },
  ])
})

test('after a failure the agent can try again, and reply without AI', async () => {
  open({
    'GET /api/agent/tickets/7/suggestion': [answer({ ...ready, status: 'FAILED', draft: null, sources: [] })],
    'POST /api/agent/tickets/7/suggestion': [answer({ ...ready, id: 41, status: 'PENDING', draft: null, sources: [] })],
  })
  expect(await screen.findByText(/the AI is unavailable/)).toBeVisible()
  expect(screen.getByRole('button', { name: 'Send reply' })).toBeEnabled()
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByText(/The AI is working on a suggestion/)).toBeVisible()
})

test('without a matching source there is no draft to copy', async () => {
  open({ 'GET /api/agent/tickets/7/suggestion': [answer({ ...ready, draft: null, sources: [] })] })
  expect(await screen.findByText(/^No draft:/)).toBeVisible()
  expect(screen.queryByRole('button', { name: 'Copy draft to reply' })).not.toBeInTheDocument()
})

test('with AI switched off the page has no AI parts', async () => {
  open({ 'GET /api/agent/tickets/7/suggestion': [answer(null, false)] })
  await screen.findByRole('button', { name: 'Send reply' })
  expect(screen.queryByRole('region', { name: 'AI suggestion' })).not.toBeInTheDocument()
  expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
})

test('a ticket becomes an AI example only if the agent chooses it', async () => {
  const done = {
    ...ticket,
    category: 'HARDWARE',
    priority: 'URGENT',
    status: 'IN_PROGRESS',
    assignedTo: agents[0],
    messages: [{ id: 1, author: 'Amir Agent', body: 'Call 555.', createdAt: ticket.createdAt }],
  }
  const conflict = { status: 409, body: { detail: 'Try again.' } }
  const fetchMock = open(
    {
      'GET /api/agent/tickets/7': [ok(done), ok(done)],
      'GET /api/agent/tickets/7/suggestion': [answer(ready)],
      'POST /api/agent/tickets/7/resolve': [conflict, ok({ ...done, status: 'RESOLVED' })],
    },
    done,
  )
  const checkbox = await screen.findByRole('checkbox', { name: /use this ticket as an example/ })
  expect(checkbox).not.toBeChecked()
  await userEvent.click(screen.getByRole('button', { name: 'Resolve ticket' }))
  await screen.findByText('Try again.')

  await userEvent.click(checkbox)
  await userEvent.click(screen.getByRole('button', { name: 'Resolve ticket' }))
  expect(await screen.findByText('Resolved')).toBeVisible()
  expect(sent(fetchMock, '/api/agent/tickets/7/resolve').map((body) => body.useAsExample)).toEqual([false, true])
})
