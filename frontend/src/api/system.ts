import { request } from './http'
import { setToken, token } from '../auth/token'
import type { MenuNode, MenuPayload, OssConfig, OssItem, RoleItem, RoleOption, RolePayload, UserItem, UserPayload } from './types'

export function listUsers() {
  return request<UserItem[]>('/api/system/users')
}

export function listRoleOptions() {
  return request<RoleOption[]>('/api/system/users/role-options')
}

export function createUser(payload: UserPayload) {
  return request<void>('/api/system/users', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateUser(userId: number, payload: UserPayload) {
  return request<void>(`/api/system/users/${userId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function resetPassword(userId: number, password: string) {
  return request<void>(`/api/system/users/${userId}/password`, {
    method: 'PUT',
    body: JSON.stringify({ password }),
  })
}

export function deleteUser(userId: number) {
  return request<void>(`/api/system/users/${userId}`, { method: 'DELETE' })
}

export function listRoles() {
  return request<RoleItem[]>('/api/system/roles')
}

export function createRole(payload: RolePayload) {
  return request<void>('/api/system/roles', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateRole(roleId: number, payload: RolePayload) {
  return request<void>(`/api/system/roles/${roleId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteRole(roleId: number) {
  return request<void>(`/api/system/roles/${roleId}`, { method: 'DELETE' })
}

export function listMenus() {
  return request<MenuNode[]>('/api/system/menus')
}

export function createMenu(payload: MenuPayload) {
  return request<void>('/api/system/menus', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateMenu(menuId: number, payload: MenuPayload) {
  return request<void>(`/api/system/menus/${menuId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteMenu(menuId: number) {
  return request<void>(`/api/system/menus/${menuId}`, { method: 'DELETE' })
}

export function getOssConfig() {
  return request<OssConfig>('/api/system/oss/config')
}

export function saveOssConfig(payload: OssConfig) {
  return request<void>('/api/system/oss/config', {
    method: 'PUT',
    body: JSON.stringify({
      endpoint: payload.endpoint,
      accessKey: payload.accessKey,
      secretKey: payload.secretKey,
      bucketName: payload.bucketName,
      https: payload.https,
    }),
  })
}

export function listOss(originalName = '') {
  const query = originalName.trim() ? `?originalName=${encodeURIComponent(originalName.trim())}` : ''
  return request<OssItem[]>(`/api/system/oss${query}`)
}

export function uploadOss(file: File) {
  const body = new FormData()
  body.append('file', file)
  return request<OssItem>('/api/system/oss', { method: 'POST', body })
}

export async function downloadOss(item: OssItem) {
  const headers = new Headers()
  if (token.value) {
    headers.set('Authorization', `Bearer ${token.value}`)
  }
  const response = await fetch(`/api/system/oss/${item.ossId}/download`, { headers })
  if (response.status === 401) {
    setToken('')
    if (!window.location.pathname.startsWith('/login')) {
      window.location.assign('/login')
    }
    throw new Error('请先登录')
  }
  if (!response.ok) {
    throw new Error('下载失败')
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = item.originalName
  link.click()
  URL.revokeObjectURL(url)
}

export function deleteOss(ossId: number) {
  return request<void>(`/api/system/oss/${ossId}`, { method: 'DELETE' })
}
