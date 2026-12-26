import { useCallback } from 'react'
import { Link, useSearchParams } from 'react-router'
import { listQueue, type QueueView } from '../api/tickets'
import { usePolled } from '../api/usePolled'
import Badge from '../components/Badge'
import { dateTime, label } from '../components/labels'

export default function QueuePage() {
  const [params] = useSearchParams()
  const view: QueueView = params.get('view') === 'resolved' ? 'RESOLVED' : 'ACTIVE'
  // The key gives each view its own table, so one never shows the other's tickets while loading.
  return <Queue key={view} view={view} />
}

function Queue({ view }: { view: QueueView }) {
  const { data: tickets, error } = usePolled(useCallback(() => listQueue(view), [view]))
  const active = view === 'ACTIVE'

  return (
    <>
      <h1>Ticket queue</h1>
      <nav className="tabs">
        <Link to="/queue" aria-current={active ? 'page' : undefined}>
          Active
        </Link>
        <Link to="/queue?view=resolved" aria-current={active ? undefined : 'page'}>
          Recently resolved
        </Link>
      </nav>
      {error && <p role="alert">{error}</p>}
      {tickets?.length === 0 && <p>{active ? 'The queue is empty.' : 'No resolved tickets yet.'}</p>}
      {tickets && tickets.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Ticket</th>
              <th>Priority</th>
              <th>Category</th>
              <th>Status</th>
              <th>Assigned to</th>
              <th>From</th>
              <th>Created</th>
            </tr>
          </thead>
          <tbody>
            {tickets.map((ticket) => (
              <tr key={ticket.id}>
                <td>
                  <Link to={`/queue/${ticket.id}`}>{ticket.title}</Link>
                </td>
                <td>{ticket.priority ? <Badge value={ticket.priority} /> : 'Not set'}</td>
                <td>{ticket.category ? label(ticket.category) : 'Not set'}</td>
                <td>
                  <Badge value={ticket.status} />
                </td>
                <td>{ticket.assignedTo?.displayName ?? 'Nobody'}</td>
                <td>{ticket.createdBy}</td>
                <td>{dateTime(ticket.createdAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </>
  )
}
