import { failureMessage, request } from './http'
import { expireLogin, token } from '../auth/token'
import type { ChatFollowUp, ConfigItem, ConfigPayload, ConsoleOverview, DictDataItem, DictDataPayload, DictTypeItem, DictTypePayload, KbChunkPage, KbDocument, MenuNode, MenuPayload, OssConfig, OssItem, RoleItem, RoleOption, RolePayload, UserItem, UserPayload } from './types'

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

export function updateUser(userId: string, payload: UserPayload) {
  return request<void>(`/api/system/users/${userId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function resetPassword(userId: string, password: string) {
  return request<void>(`/api/system/users/${userId}/password`, {
    method: 'PUT',
    body: JSON.stringify({ password }),
  })
}

export function deleteUser(userId: string) {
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

export function updateRole(roleId: string, payload: RolePayload) {
  return request<void>(`/api/system/roles/${roleId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteRole(roleId: string) {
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

export function updateMenu(menuId: string, payload: MenuPayload) {
  return request<void>(`/api/system/menus/${menuId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteMenu(menuId: string) {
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
    expireLogin(await failureMessage(response, '请先登录'))
  }
  if (!response.ok) {
    throw new Error(await failureMessage(response, '下载失败'))
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = item.originalName
  link.click()
  URL.revokeObjectURL(url)
}

export function deleteOss(ossId: string) {
  return request<void>(`/api/system/oss/${ossId}`, { method: 'DELETE' })
}

export function consoleOverview() {
  return request<ConsoleOverview>('/api/console/overview')
}

export function listFollowUps() {
  return request<ChatFollowUp[]>('/api/chat/follow-ups')
}

export function updateFollowUpStatus(followUpId: string, status: string) {
  return request<void>(`/api/chat/follow-ups/${followUpId}/status`, {
    method: 'PUT',
    body: JSON.stringify({ status }),
  })
}

export function listDocuments() {
  return request<KbDocument[]>('/api/rag/documents')
}

export function uploadDocument(file: File) {
  const body = new FormData()
  body.append('file', file)
  return request<KbDocument>('/api/rag/documents', { method: 'POST', body })
}

export function deleteDocument(docId: string) {
  return request<void>(`/api/rag/documents/${docId}`, { method: 'DELETE' })
}

export function listChunks(docId: string, keyword = '') {
  const query = keyword.trim() ? `?keyword=${encodeURIComponent(keyword.trim())}` : ''
  return request<KbChunkPage>(`/api/rag/documents/${docId}/chunks${query}`)
}

export function listDictTypes() {
  return request<DictTypeItem[]>('/api/system/dict/types')
}

export function createDictType(payload: DictTypePayload) {
  return request<void>('/api/system/dict/types', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateDictType(dictId: string, payload: DictTypePayload) {
  return request<void>(`/api/system/dict/types/${dictId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteDictType(dictId: string) {
  return request<void>(`/api/system/dict/types/${dictId}`, { method: 'DELETE' })
}

export function listDictData(dictType: string) {
  return request<DictDataItem[]>(`/api/system/dict/data?dictType=${encodeURIComponent(dictType)}`)
}

export function createDictData(payload: DictDataPayload) {
  return request<void>('/api/system/dict/data', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateDictData(dictCode: string, payload: DictDataPayload) {
  return request<void>(`/api/system/dict/data/${dictCode}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteDictData(dictCode: string) {
  return request<void>(`/api/system/dict/data/${dictCode}`, { method: 'DELETE' })
}

export function listConfigs() {
  return request<ConfigItem[]>('/api/system/configs')
}

export function createConfig(payload: ConfigPayload) {
  return request<void>('/api/system/configs', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateConfig(configId: string, payload: ConfigPayload) {
  return request<void>(`/api/system/configs/${configId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteConfig(configId: string) {
  return request<void>(`/api/system/configs/${configId}`, { method: 'DELETE' })
}
