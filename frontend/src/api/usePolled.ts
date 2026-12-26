import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from './client'

const POLL_INTERVAL_MS = 10_000

/** Loads data and keeps it fresh. `load` must be stable, or loading restarts on every render. */
export function usePolled<T>(load: () => Promise<T>) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState('')
  // Only the newest request or update may change the data, so that a slow poll cannot
  // overwrite the result of something the agent has done in the meantime.
  const newest = useRef(0)

  /** Returns what was loaded, or undefined if loading failed. */
  const refresh = useCallback(async (): Promise<T | undefined> => {
    const current = ++newest.current
    try {
      const loaded = await load()
      if (current === newest.current) {
        setData(loaded)
        setError('')
      }
      return loaded
    } catch (cause) {
      if (current === newest.current) setError(errorMessage(cause))
      return undefined
    }
  }, [load])

  const replace = useCallback((updated: T) => {
    newest.current++
    setData(updated)
    setError('')
  }, [])

  useEffect(() => {
    const requests = newest
    // oxlint-disable-next-line react/set-state-in-effect -- state changes only after the response arrives
    void refresh()
    const timer = setInterval(refresh, POLL_INTERVAL_MS)
    return () => {
      clearInterval(timer)
      requests.current++
    }
  }, [refresh])

  return { data, error, refresh, replace }
}
