import { type FormEvent, useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import type { User } from '../api/auth'
import { ApiError, errorMessage } from '../api/client'
import { getSuggestion, requestSuggestion, type Suggestion } from '../api/suggestions'
import {
  type Agent,
  type AgentTicket,
  assignTicket,
  CATEGORIES,
  type Category,
  getAgentTicket,
  listAgents,
  PRIORITIES,
  type Priority,
  replyToTicket,
  resolveTicket,
  triageTicket,
} from '../api/tickets'
import { usePolled } from '../api/usePolled'
import Badge from '../components/Badge'
import Conversation from '../components/Conversation'
import { dateTime, label } from '../components/labels'
import SuggestionPanel from '../components/SuggestionPanel'

/** Mirrors the server's rules, so the agent can see what is missing before trying. */
function stepsBeforeResolving(ticket: AgentTicket, user: User): string[] {
  const steps = []
  if (ticket.assignedTo && ticket.assignedTo.id !== user.id) steps.push('assign the ticket to yourself')
  if (!ticket.category) steps.push('set a category')
  if (!ticket.priority) steps.push('set a priority')
  // Replying to an unassigned ticket also assigns it, so that needs no step of its own.
  if (ticket.messages.length === 0) steps.push('reply to the user')
  return steps
}

export default function AgentTicketPage({ user }: { user: User }) {
  const id = useParams().id!
  const { data: ticket, error: loadError, refresh, replace } = usePolled(useCallback(() => getAgentTicket(id), [id]))
  const ai = usePolled(useCallback(() => getSuggestion(id), [id]))
  const [agents, setAgents] = useState<Agent[]>([])
  const [reply, setReply] = useState('')
  // The ticket version the agent had in front of them when they started typing. The page keeps
  // refreshing, so sending the latest version would hide changes the agent may not have noticed.
  const [replyVersion, setReplyVersion] = useState(0)
  // Set while the reply is based on an AI draft, so the server can record how it was used.
  const [draftFrom, setDraftFrom] = useState<number>()
  const [useAsExample, setUseAsExample] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    listAgents()
      .then(setAgents)
      .catch((cause) => setError(errorMessage(cause)))
  }, [])

  /** Returns whether the change was saved. */
  async function save(sentVersion: number, change: Promise<AgentTicket>): Promise<boolean> {
    setBusy(true)
    setError('')
    try {
      const updated = await change
      replace(updated)
      // The agent's own change must not count as somebody else's.
      setReplyVersion((version) => (version === sentVersion ? updated.version : version))
      return true
    } catch (cause) {
      setError(errorMessage(cause))
      if (cause instanceof ApiError && cause.status === 409) {
        // The agent has now been told, so the reply may be sent again on the version they see.
        const latest = await refresh()
        if (latest) setReplyVersion(latest.version)
      }
      return false
    } finally {
      setBusy(false)
    }
  }

  async function handleReply(event: FormEvent) {
    event.preventDefault()
    if (ticket && (await save(replyVersion, replyToTicket(ticket.id, replyVersion, reply, draftFrom)))) {
      setReply('')
      setDraftFrom(undefined)
      if (draftFrom) void ai.refresh()
    }
  }

  function handleTriage(category: Category | null, priority: Priority | null) {
    if (ticket) void save(ticket.version, triageTicket(ticket, category, priority))
  }

  function handleReplyChange(text: string) {
    if (ticket && reply === '') setReplyVersion(ticket.version)
    if (text === '') setDraftFrom(undefined)
    setReply(text)
  }

  /** Only fills in the reply box. Nothing is sent until the agent presses "Send reply". */
  function handleUseDraft({ id: suggestionId, draft }: Suggestion) {
    handleReplyChange(draft!)
    setDraftFrom(suggestionId)
  }

  async function handleRequestSuggestion() {
    setBusy(true)
    setError('')
    try {
      ai.replace(await requestSuggestion(id))
    } catch (cause) {
      setError(errorMessage(cause))
    } finally {
      setBusy(false)
    }
  }

  if (!ticket) return loadError ? <p role="alert">{loadError}</p> : <p>Loading…</p>

  const resolved = ticket.status === 'RESOLVED'
  const locked = busy || resolved
  const suggestion = ai.data?.suggestion ?? null
  const missing = stepsBeforeResolving(ticket, user)
  // Keeps the current assignee visible even if the list of agents could not be loaded.
  const assignable =
    ticket.assignedTo && !agents.some((agent) => agent.id === ticket.assignedTo?.id)
      ? [...agents, ticket.assignedTo]
      : agents

  return (
    <>
      <Link to="/queue">Back to the queue</Link>
      <div className="heading">
        <h1>{ticket.title}</h1>
        <Badge value={ticket.status} />
      </div>
      <p className="muted">
        From {ticket.createdBy}, {dateTime(ticket.createdAt)}
      </p>

      <div className="fields">
        <label>
          Category
          <select
            disabled={locked}
            value={ticket.category ?? ''}
            onChange={(e) => handleTriage((e.target.value || null) as Category | null, ticket.priority)}
          >
            <option value="">Not set</option>
            {CATEGORIES.map((category) => (
              <option key={category} value={category}>
                {label(category)}
              </option>
            ))}
          </select>
        </label>
        <label>
          Priority
          <select
            disabled={locked}
            value={ticket.priority ?? ''}
            onChange={(e) => handleTriage(ticket.category, (e.target.value || null) as Priority | null)}
          >
            <option value="">Not set</option>
            {PRIORITIES.map((priority) => (
              <option key={priority} value={priority}>
                {label(priority)}
              </option>
            ))}
          </select>
        </label>
        <label>
          Assigned to
          <select
            disabled={locked}
            value={ticket.assignedTo?.id ?? ''}
            onChange={(e) => save(ticket.version, assignTicket(ticket, Number(e.target.value)))}
          >
            <option value="" disabled>
              Nobody
            </option>
            {assignable.map((agent) => (
              <option key={agent.id} value={agent.id}>
                {agent.displayName}
              </option>
            ))}
          </select>
        </label>
      </div>

      {(error || loadError) && <p role="alert">{error || loadError}</p>}
      <Conversation description={ticket.description} messages={ticket.messages} />

      {ai.error && <p className="muted">The AI suggestion could not be loaded. You can still reply yourself.</p>}
      {ai.data?.enabled && (
        <SuggestionPanel
          suggestion={suggestion}
          triage={ticket}
          resolved={resolved}
          busy={busy}
          replyStarted={reply !== ''}
          onRequest={handleRequestSuggestion}
          onAcceptTriage={() => suggestion && handleTriage(suggestion.category, suggestion.priority)}
          onUseDraft={() => suggestion && handleUseDraft(suggestion)}
        />
      )}

      {!resolved && (
        <form onSubmit={handleReply}>
          <label>
            Reply to {ticket.createdBy}
            <textarea
              required
              maxLength={10000}
              rows={6}
              value={reply}
              onChange={(e) => handleReplyChange(e.target.value)}
            />
          </label>
          {draftFrom && (
            <p className="muted">
              Based on the AI draft. Compare it with the sources and remove promises nobody has made.
            </p>
          )}
          {ai.data?.enabled && (
            <label className="checkbox">
              <input type="checkbox" checked={useAsExample} onChange={(e) => setUseAsExample(e.target.checked)} />
              When resolving, let the AI use this ticket as an example. Not if it contains personal details.
            </label>
          )}
          <div className="actions">
            <button className="primary" disabled={busy}>
              Send reply
            </button>
            <button
              type="button"
              disabled={busy || missing.length > 0}
              onClick={() => save(ticket.version, resolveTicket(ticket, useAsExample))}
            >
              Resolve ticket
            </button>
          </div>
          {missing.length > 0 && <p className="muted">To resolve: {missing.join(', ')}.</p>}
        </form>
      )}
    </>
  )
}
