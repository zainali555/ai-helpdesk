import { type FormEvent, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { errorMessage } from '../api/client'
import { createTicket } from '../api/tickets'

export default function NewTicketPage() {
  const navigate = useNavigate()
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const { id } = await createTicket(title, description)
      await navigate(`/tickets/${id}`)
    } catch (cause) {
      setError(errorMessage(cause))
      setBusy(false)
    }
  }

  return (
    <>
      <Link to="/tickets">Back to my tickets</Link>
      <h1>New ticket</h1>
      <form onSubmit={handleSubmit}>
        <label>
          Title
          <input required maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />
        </label>
        <label>
          What is the problem?
          <textarea
            required
            maxLength={5000}
            rows={8}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </label>
        {error && <p role="alert">{error}</p>}
        <div>
          <button className="primary" disabled={busy}>
            Create ticket
          </button>
        </div>
      </form>
    </>
  )
}
