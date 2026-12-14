import { failureMessage, request } from './http'
import { expireLogin, token } from '../auth/token'
import type {
  ChatFollowUp,
  ConfigItem,
  ConfigPayload,
  ConsoleOverview,
  DictDataItem,
  DictDataPayload,
  DictTypeItem,
  DictTypePayload,
  KbChunkPage,
  KbDocument,
  LoginLogItem,
  LoginLogQuery,
  MenuNode,
  MenuPayload,
  ModelUsageLogItem,
  ModelUsageLogQuery,
  OperLogItem,
  OperLogQuery,
  OssConfig,
  OssItem,
  PageResult,
  RoleItem,
  RoleOption,
  RolePayload,
  UserItem,
  UserPayload,
} from './types'

function pageQuery(page: number, size: number, extra: Record<string, string> = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size), ...extra })
  return `?${params}`
}

/** el-pagination 要求 total/page/size 必须是 number；后端 Long 常被序列化成字符串 */
async function requestPage<T>(path: string): Promise<PageResult<T>> {
  const data = await request<PageResult<T>>(path)
  return {
    records: data.records,
    total: Number(data.total),
    page: Number(data.page),
    size: Number(data.size),
  }
}

export function listUsers(page = 1, size = 10) {
  return requestPage<UserItem>(`/api/system/users${pageQuery(page, size)}`)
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

export function kickUser(userId: string) {
  return request<void>(`/api/system/users/${userId}/kick`, { method: 'POST' })
}

export function listRoles(page = 1, size = 10) {
  return requestPage<RoleItem>(`/api/system/roles${pageQuery(page, size)}`)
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

export function listOss(originalName = '', page = 1, size = 10) {
  const extra: Record<string, string> = {}
  if (originalName.trim()) {
    extra.originalName = originalName.trim()
  }
  return requestPage<OssItem>(`/api/system/oss${pageQuery(page, size, extra)}`)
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

export function listFollowUps(page = 1, size = 10) {
  return requestPage<ChatFollowUp>(`/api/chat/follow-ups${pageQuery(page, size)}`)
}

export function updateFollowUpStatus(followUpId: string, status: string) {
  return request<void>(`/api/chat/follow-ups/${followUpId}/status`, {
    method: 'PUT',
    body: JSON.stringify({ status }),
  })
}

export function listDocuments(page = 1, size = 10) {
  return requestPage<KbDocument>(`/api/rag/documents${pageQuery(page, size)}`)
}

export function uploadDocument(file: File) {
  const body = new FormData()
  body.append('file', file)
  return request<KbDocument>('/api/rag/documents', { method: 'POST', body })
}

export function deleteDocument(docId: string) {
  return request<void>(`/api/rag/documents/${docId}`, { method: 'DELETE' })
}

export async function listChunks(docId: string, keyword = '', page = 1, size = 10) {
  const extra: Record<string, string> = {}
  if (keyword.trim()) {
    extra.keyword = keyword.trim()
  }
  const data = await request<KbChunkPage>(`/api/rag/documents/${docId}/chunks${pageQuery(page, size, extra)}`)
  return {
    ...data,
    total: Number(data.total),
    page: Number(data.page),
    size: Number(data.size),
  }
}

export function listDictTypes(page = 1, size = 10) {
  return requestPage<DictTypeItem>(`/api/system/dict/types${pageQuery(page, size)}`)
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

export function listDictData(dictType: string, page = 1, size = 10) {
  return requestPage<DictDataItem>(`/api/system/dict/data${pageQuery(page, size, { dictType })}`)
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

export function listConfigs(page = 1, size = 10) {
  return requestPage<ConfigItem>(`/api/system/configs${pageQuery(page, size)}`)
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

export function listLoginLogs(page = 1, size = 10, query: LoginLogQuery = {}) {
  const extra: Record<string, string> = {}
  if (query.userName) {
    extra.userName = query.userName
  }
  if (query.nickName) {
    extra.nickName = query.nickName
  }
  if (query.status) {
    extra.status = query.status
  }
  if (query.deviceType) {
    extra.deviceType = query.deviceType
  }
  return requestPage<LoginLogItem>(`/api/system/login-logs${pageQuery(page, size, extra)}`)
}

export function clearLoginLogs(beforeDays?: number) {
  const query = beforeDays == null ? '' : `?beforeDays=${beforeDays}`
  return request<void>(`/api/system/login-logs${query}`, { method: 'DELETE' })
}

export function exportLoginLogs() {
  return downloadFile('/api/system/login-logs/export', 'login-logs.csv')
}

export function listOperLogs(page = 1, size = 10, query: OperLogQuery = {}) {
  const extra: Record<string, string> = {}
  if (query.title) {
    extra.title = query.title
  }
  if (query.operName) {
    extra.operName = query.operName
  }
  if (query.businessType != null) {
    extra.businessType = String(query.businessType)
  }
  if (query.status != null) {
    extra.status = String(query.status)
  }
  return requestPage<OperLogItem>(`/api/system/oper-logs${pageQuery(page, size, extra)}`)
}

export function clearOperLogs(beforeDays?: number) {
  const query = beforeDays == null ? '' : `?beforeDays=${beforeDays}`
  return request<void>(`/api/system/oper-logs${query}`, { method: 'DELETE' })
}

export function exportOperLogs() {
  return downloadFile('/api/system/oper-logs/export', 'oper-logs.csv')
}

export function listModelUsageLogs(page = 1, size = 10, query: ModelUsageLogQuery = {}) {
  const extra: Record<string, string> = {}
  if (query.modelName) {
    extra.modelName = query.modelName
  }
  if (query.stream != null) {
    extra.stream = String(query.stream)
  }
  return requestPage<ModelUsageLogItem>(`/api/system/model-usage-logs${pageQuery(page, size, extra)}`)
}

async function downloadFile(path: string, filename: string) {
  const headers = new Headers()
  if (token.value) {
    headers.set('Authorization', `Bearer ${token.value}`)
  }
  const response = await fetch(path, { headers })
  if (response.status === 401) {
    expireLogin(await failureMessage(response, '请先登录'))
  }
  if (!response.ok) {
    throw new Error(await failureMessage(response, '导出失败'))
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
