import { useCallback } from 'react'
import { Link, useParams } from 'react-router'
import { getMyTicket } from '../api/tickets'
import { usePolled } from '../api/usePolled'
import Badge from '../components/Badge'
import Conversation from '../components/Conversation'
import { dateTime } from '../components/labels'

export default function MyTicketPage() {
  const id = useParams().id!
  const { data: ticket, error } = usePolled(useCallback(() => getMyTicket(id), [id]))

  return (
    <>
      <Link to="/tickets">Back to my tickets</Link>
      {error && <p role="alert">{error}</p>}
      {ticket && (
        <>
          <div className="heading">
            <h1>{ticket.title}</h1>
            <Badge value={ticket.status} />
          </div>
          <p className="muted">
            Created {dateTime(ticket.createdAt)}.{' '}
            {ticket.assignedTo ? `${ticket.assignedTo} is helping you.` : 'Waiting for an agent.'}
          </p>
          <Conversation description={ticket.description} messages={ticket.messages} />
        </>
      )}
    </>
  )
}
