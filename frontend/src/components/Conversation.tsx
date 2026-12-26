import type { Message } from '../api/tickets'
import { dateTime } from './labels'

interface Props {
  description: string
  messages: Message[]
}

export default function Conversation({ description, messages }: Props) {
  return (
    <>
      <p className="card message">{description}</p>
      {messages.length > 0 && (
        <ul className="messages" aria-label="Replies">
          {messages.map((message) => (
            <li key={message.id} className="card">
              <p className="muted">
                {message.author}, {dateTime(message.createdAt)}
              </p>
              <p className="message">{message.body}</p>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
