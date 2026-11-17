import { ref } from 'vue'
import { request } from '../api/http'
import type { LoginResult, MenuNode, Profile } from '../api/types'
import { setToken } from './token'

export const profile = ref<Profile | null>(null)
export const menus = ref<MenuNode[]>([])

export async function login(userName: string, password: string) {
  const data = await request<LoginResult>('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify({ userName, password }),
  })
  setToken(data.token)
}

export async function loadProfile() {
  profile.value = await request<Profile>('/api/auth/me')
}

export async function loadSession() {
  const [me, menuTree] = await Promise.all([
    request<Profile>('/api/auth/me'),
    request<MenuNode[]>('/api/auth/menus'),
  ])
  profile.value = me
  menus.value = menuTree
}

export async function logout() {
  try {
    await request<void>('/api/auth/logout', { method: 'POST' })
  } catch {
    // 退出时令牌可能已经失效，本地仍然清掉。
  }
  setToken('')
  profile.value = null
  menus.value = []
  window.location.assign('/login')
}

export function hasPerm(permission: string) {
  const permissions = profile.value?.permissions ?? []
  return permissions.includes('*:*:*') || permissions.includes(permission)
}
