import type { ApiResponse } from './types'
import { expireLogin, token } from '../auth/token'

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.body != null && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (token.value) {
    headers.set('Authorization', `Bearer ${token.value}`)
  }
  const response = await fetch(path, { ...init, headers })
  if (response.status === 401) {
    expireLogin(await failureMessage(response, '请先登录'))
  }
  const body = await readBody<T>(response)
  if (!response.ok || !body?.success) {
    throw new Error(body?.message || '请求失败')
  }
  return body.data
}

export async function failureMessage(response: Response, fallback: string) {
  const body = await readBody<unknown>(response)
  return body?.message || fallback
}

async function readBody<T>(response: Response): Promise<ApiResponse<T> | null> {
  try {
    return (await response.json()) as ApiResponse<T>
  } catch {
    return null
  }
}
