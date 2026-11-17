import { request } from './http'
import type { ChatSession, ChatTurn } from './types'

export function listSessions() {
  return request<ChatSession[]>('/api/chat/sessions')
}

export function createSession() {
  return request<ChatSession>('/api/chat/sessions', { method: 'POST' })
}

export function listMessages(memoryId: string) {
  return request<ChatTurn[]>(`/api/chat/sessions/${memoryId}/messages`)
}

export function listGuestMessages(memoryId: string) {
  return request<ChatTurn[]>(`/api/chat/guest/${encodeURIComponent(memoryId)}/messages`)
}

export function deleteSession(memoryId: string) {
  return request<void>(`/api/chat/sessions/${encodeURIComponent(memoryId)}`, { method: 'DELETE' })
}
