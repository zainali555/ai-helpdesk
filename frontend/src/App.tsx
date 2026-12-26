import { useEffect, useState } from 'react'
import { Navigate, Route, Routes } from 'react-router'
import { currentUser, logout, type User } from './api/auth'
import { SESSION_EXPIRED } from './api/client'
import AgentTicketPage from './pages/AgentTicketPage'
import LoginPage from './pages/LoginPage'
import MyTicketPage from './pages/MyTicketPage'
import MyTicketsPage from './pages/MyTicketsPage'
import NewTicketPage from './pages/NewTicketPage'
import QueuePage from './pages/QueuePage'

type Session = { state: 'loading' } | { state: 'error' } | { state: 'ready'; user: User | null }

export default function App() {
  const [session, setSession] = useState<Session>({ state: 'loading' })

  useEffect(() => {
    currentUser()
      .then((user) => setSession({ state: 'ready', user }))
      .catch(() => setSession({ state: 'error' }))

    const showLogin = () => setSession({ state: 'ready', user: null })
    window.addEventListener(SESSION_EXPIRED, showLogin)
    return () => window.removeEventListener(SESSION_EXPIRED, showLogin)
  }, [])

  if (session.state === 'loading') return <p className="notice">Loading…</p>
  if (session.state === 'error') {
    return (
      <p className="notice" role="alert">
        The server is not responding. Reload the page to try again.
      </p>
    )
  }

  const { user } = session
  if (!user) return <LoginPage onLogin={(loggedIn) => setSession({ state: 'ready', user: loggedIn })} />

  const home = user.role === 'AGENT' ? '/queue' : '/tickets'

  async function handleLogout() {
    try {
      await logout()
      setSession({ state: 'ready', user: null })
    } catch {
      setSession({ state: 'error' })
    }
  }

  return (
    <>
      <header className="topbar">
        <strong>Helpdesk</strong>
        <span>
          {user.displayName} <button onClick={handleLogout}>Log out</button>
        </span>
      </header>
      <main>
        <Routes>
          {user.role === 'AGENT' ? (
            <>
              <Route path="/queue" element={<QueuePage />} />
              <Route path="/queue/:id" element={<AgentTicketPage user={user} />} />
            </>
          ) : (
            <>
              <Route path="/tickets" element={<MyTicketsPage />} />
              <Route path="/tickets/new" element={<NewTicketPage />} />
              <Route path="/tickets/:id" element={<MyTicketPage />} />
            </>
          )}
          <Route path="*" element={<Navigate to={home} replace />} />
        </Routes>
      </main>
    </>
  )
}
