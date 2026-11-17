import { request } from './http'
import type { MenuNode, MenuPayload, RoleItem, RoleOption, RolePayload, UserItem, UserPayload } from './types'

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
