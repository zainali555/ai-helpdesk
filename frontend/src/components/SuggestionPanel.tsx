import { Link } from 'react-router'
import type { Suggestion } from '../api/suggestions'
import { label } from './labels'

interface Props {
  suggestion: Suggestion | null
  /** What the ticket has now. */
  triage: Pick<Suggestion, 'category' | 'priority'>
  resolved: boolean
  busy: boolean
  /** The agent's own text must not be overwritten. */
  replyStarted: boolean
  onRequest: () => void
  onAcceptTriage: () => void
  onUseDraft: () => void
}

export default function SuggestionPanel(props: Props) {
  const { suggestion, resolved } = props
  if (resolved && suggestion?.status !== 'READY') return null
  return (
    <section className="card suggestion" aria-label="AI suggestion">
      <div className="heading">
        <h2>AI suggestion</h2>
        <span className="muted">
          Only agents see this{suggestion?.model && `. Written by ${suggestion.model}, may be wrong`}
        </span>
      </div>
      <Content {...props} />
    </section>
  )
}

function Content(props: Props) {
  const { suggestion, busy, onRequest } = props
  if (!suggestion || suggestion.status === 'FAILED') {
    return (
      <div className="actions">
        <span>
          {suggestion ? 'No suggestion: the AI is unavailable. You can still reply yourself.' : 'No suggestion yet.'}
        </span>
        <button type="button" disabled={busy} onClick={onRequest}>
          {suggestion ? 'Try again' : 'Ask for a suggestion'}
        </button>
      </div>
    )
  }
  if (suggestion.status === 'PENDING') {
    return <p>The AI is working on a suggestion. You do not have to wait for it.</p>
  }
  return <ReadySuggestion {...props} suggestion={suggestion} />
}

function ReadySuggestion({
  suggestion,
  triage,
  resolved,
  busy,
  replyStarted,
  onAcceptTriage,
  onUseDraft,
}: Props & { suggestion: Suggestion }) {
  const { category, priority, draft, draftUse, sources } = suggestion
  const usesEarlierTicket = sources.some((source) => source.sourceType === 'TICKET')
  const accepted = triage.category === category && triage.priority === priority
  return (
    <>
      <div className="actions">
        <span>
          Category <strong>{label(category!)}</strong>, priority <strong>{label(priority!)}</strong>
        </span>
        {!resolved && (
          <button type="button" disabled={busy || accepted} onClick={onAcceptTriage}>
            {accepted ? 'Same as the ticket' : 'Use category and priority'}
          </button>
        )}
      </div>

      {draft === null ? (
        <p>No draft: no help article or earlier ticket fits this problem.</p>
      ) : (
        <div className="compare">
          <div>
            <h3>AI draft, {draftUse ? 'already used' : 'not sent'}</h3>
            <p className="message draft">{draft}</p>
            {draftUse && (
              <p className="muted">
                An agent sent this draft {draftUse === 'SENT_UNCHANGED' ? 'unchanged' : 'after editing it'}.
              </p>
            )}
            {!draftUse && !resolved && (
              <>
                <div className="reminder" role="note">
                  <strong>Check before you send:</strong>
                  <ul>
                    <li>Is an urgent step from the sources missing, such as a number to call?</li>
                    <li>Does it promise something nobody has done, such as “we are investigating”?</li>
                    {usesEarlierTicket && (
                      <li>
                        Does it repeat details or actions from an earlier ticket? Those were about someone else.
                      </li>
                    )}
                  </ul>
                </div>
                <button type="button" disabled={busy || replyStarted} onClick={onUseDraft}>
                  Copy draft to reply
                </button>
                {replyStarted && <p className="muted">Clear your reply first to use the draft.</p>}
              </>
            )}
          </div>
          <div>
            <h3>Sources given to the AI</h3>
            <ul className="sources">
              {sources.map((source) => (
                <li key={`${source.sourceType}-${source.sourceId}`}>
                  <span className="muted">
                    {source.sourceType === 'ARTICLE' ? (
                      'Help article'
                    ) : (
                      <>
                        <Link to={`/queue/${source.sourceId}`}>Earlier ticket</Link>, another user's problem
                      </>
                    )}
                  </span>
                  <h4>{source.title}</h4>
                  <p className="message">{source.content}</p>
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}
    </>
  )
}
