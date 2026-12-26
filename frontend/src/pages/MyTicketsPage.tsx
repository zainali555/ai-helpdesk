import { Link } from 'react-router'
import { listMyTickets } from '../api/tickets'
import { usePolled } from '../api/usePolled'
import Badge from '../components/Badge'
import { dateTime } from '../components/labels'

export default function MyTicketsPage() {
  const { data: tickets, error } = usePolled(listMyTickets)

  return (
    <>
      <div className="heading">
        <h1>My tickets</h1>
        <Link className="button" to="/tickets/new">
          New ticket
        </Link>
      </div>
      {error && <p role="alert">{error}</p>}
      {tickets?.length === 0 && <p>You have no tickets yet.</p>}
      {tickets && tickets.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Ticket</th>
              <th>Status</th>
              <th>Updated</th>
            </tr>
          </thead>
          <tbody>
            {tickets.map((ticket) => (
              <tr key={ticket.id}>
                <td>
                  <Link to={`/tickets/${ticket.id}`}>{ticket.title}</Link>
                </td>
                <td>
                  <Badge value={ticket.status} />
                </td>
                <td>{dateTime(ticket.updatedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </>
  )
}
