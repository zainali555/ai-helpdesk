import { request, sendJson } from './client'

export const CATEGORIES = ['ACCOUNT', 'HARDWARE', 'SOFTWARE', 'NETWORK', 'OTHER'] as const
export const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'] as const

export type Status = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED'
export type Category = (typeof CATEGORIES)[number]
export type Priority = (typeof PRIORITIES)[number]
export type QueueView = 'ACTIVE' | 'RESOLVED'

export interface Message {
  id: number
  author: string
  body: string
  createdAt: string
}

export interface MyTicketSummary {
  id: number
  title: string
  status: Status
  updatedAt: string
}

export interface MyTicket {
  id: number
  title: string
  description: string
  status: Status
  assignedTo: string | null
  createdAt: string
  messages: Message[]
}

export interface Agent {
  id: number
  displayName: string
}

export interface QueueTicket {
  id: number
  title: string
  status: Status
  category: Category | null
  priority: Priority | null
  createdBy: string
  assignedTo: Agent | null
  createdAt: string
}

export interface AgentTicket extends QueueTicket {
  /** Sent back with every change, so the server can refuse changes to an outdated ticket. */
  version: number
  description: string
  messages: Message[]
}

export const listMyTickets = () => request<MyTicketSummary[]>('/api/tickets')
export const getMyTicket = (id: string) => request<MyTicket>(`/api/tickets/${id}`)
export const createTicket = (title: string, description: string) =>
  sendJson<{ id: number }>('POST', '/api/tickets', { title, description })

const agentPath = (id: number | string) => `/api/agent/tickets/${id}`

export const listAgents = () => request<Agent[]>('/api/agents')
export const listQueue = (view: QueueView) => request<QueueTicket[]>(`/api/agent/tickets?view=${view}`)
export const getAgentTicket = (id: string) => request<AgentTicket>(agentPath(id))

export const assignTicket = ({ id, version }: AgentTicket, agentId: number) =>
  sendJson<AgentTicket>('PUT', `${agentPath(id)}/assignee`, { version, agentId })
export const triageTicket = ({ id, version }: AgentTicket, category: Category | null, priority: Priority | null) =>
  sendJson<AgentTicket>('PUT', `${agentPath(id)}/triage`, { version, category, priority })
/** `version` is the one the agent was reading when they wrote the reply, not the latest one. */
export const replyToTicket = (id: number, version: number, body: string, suggestionId?: number) =>
  sendJson<AgentTicket>('POST', `${agentPath(id)}/replies`, { version, body, suggestionId })
export const resolveTicket = ({ id, version }: AgentTicket, useAsExample: boolean) =>
  sendJson<AgentTicket>('POST', `${agentPath(id)}/resolve`, { version, useAsExample })
