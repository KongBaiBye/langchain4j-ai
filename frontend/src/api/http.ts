import type { ApiResponse } from './types'
import { setToken, token } from '../auth/token'

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.body != null && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (token.value) {
    headers.set('Authorization', `Bearer ${token.value}`)
  }
  const response = await fetch(path, { ...init, headers })
  const body = (await response.json()) as ApiResponse<T>
  if (response.status === 401) {
    setToken('')
    if (!window.location.pathname.startsWith('/login')) {
      window.location.assign('/login')
    }
    throw new Error(body.message || '请先登录')
  }
  if (!response.ok || !body.success) {
    throw new Error(body.message || '请求失败')
  }
  return body.data
}
