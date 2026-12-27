import { request, sendJson } from './client'
import type { Category, Priority } from './tickets'

export interface Source {
  sourceType: 'ARTICLE' | 'TICKET'
  sourceId: number
  title: string
  content: string
  score: number
}

export interface Suggestion {
  id: number
  status: 'PENDING' | 'READY' | 'FAILED'
  category: Category | null
  priority: Priority | null
  /** Null if nothing relevant was found to base a reply on. */
  draft: string | null
  draftUse: 'SENT_UNCHANGED' | 'SENT_EDITED' | null
  model: string | null
  sources: Source[]
}

export interface SuggestionState {
  /** False if AI is switched off on the server. */
  enabled: boolean
  suggestion: Suggestion | null
}

const path = (ticketId: string) => `/api/agent/tickets/${ticketId}/suggestion`

export const getSuggestion = (ticketId: string) => request<SuggestionState>(path(ticketId))
export const requestSuggestion = (ticketId: string) => sendJson<SuggestionState>('POST', path(ticketId), {})
