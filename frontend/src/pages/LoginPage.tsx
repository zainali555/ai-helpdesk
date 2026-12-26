import { type FormEvent, useState } from 'react'
import { login, type User } from '../api/auth'
import { ApiError } from '../api/client'

export default function LoginPage({ onLogin }: { onLogin: (user: User) => void }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      onLogin(await login(email, password))
    } catch (cause) {
      const rejected = cause instanceof ApiError && cause.status === 401
      setError(rejected ? 'Email or password is incorrect.' : 'The server is not responding. Try again shortly.')
      setBusy(false)
    }
  }

  return (
    <main className="login">
      <h1>Helpdesk</h1>
      <form onSubmit={handleSubmit}>
        <label>
          Email
          <input type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Password
          <input
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        {error && <p role="alert">{error}</p>}
        <button className="primary" disabled={busy}>Log in</button>
      </form>
    </main>
  )
}
