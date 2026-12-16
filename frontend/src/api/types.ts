export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface MenuNode {
  menuId: string
  menuName: string
  parentId: string
  orderNum: number
  path: string
  component: string | null
  menuType: 'M' | 'C' | 'F'
  visible: string
  status: string
  perms: string | null
  children: MenuNode[]
}

export interface Profile {
  userId: string
  userName: string
  nickName: string
  roles: string[]
  permissions: string[]
}

export interface LoginResult {
  token: string
  userName: string
  nickName: string
}

export interface LoginLogItem {
  infoId: string
  userName: string
  nickName: string
  ipaddr: string
  deviceType: string
  status: string
  msg: string
  loginTime: string
}

export interface LoginLogQuery {
  userName?: string
  nickName?: string
  status?: string
  deviceType?: string
}

export interface OperLogItem {
  operId: string
  title: string
  operPerms: string
  businessType: number
  method: string
  requestMethod: string
  operUrl: string
  operIp: string
  operName: string
  operParam: string
  jsonResult: string
  status: number
  errorMsg: string
  operTime: string
  costTime: number
}

export interface OperLogQuery {
  title?: string
  operName?: string
  businessType?: number
  status?: number
}

export interface ModelUsageLogItem {
  usageId: string
  createTime: string
  modelName: string | null
  stream: boolean
  inputTokens: number
  outputTokens: number
  /** 输入 token 中命中缓存的部分 */
  cacheHitTokens: number
  firstTokenMs: number | null
  durationMs: number | null
  tokensPerSecond: number | null
}

export interface ModelUsageLogQuery {
  modelName?: string
  stream?: boolean
}

export interface UserItem {
  userId: string
  userName: string
  nickName: string
  status: string
  remark: string
  roleIds: string[]
  roleNames: string[]
}

export interface RoleOption {
  roleId: string
  roleName: string
}

export interface RoleItem {
  roleId: string
  roleName: string
  roleKey: string
  roleSort: number
  status: string
  remark: string
  menuIds: string[]
}

export interface UserPayload {
  userName: string
  nickName: string
  password?: string
  status: string
  remark: string
  roleIds: string[]
}

export interface RolePayload {
  roleName: string
  roleKey: string
  roleSort: number
  status: string
  remark: string
  menuIds: string[]
}

export interface ChatSession {
  memoryId: string
  title: string
  updateTime: string
}

export interface ChatTurn {
  role: 'user' | 'assistant'
  text: string
}

export interface OssConfig {
  ossConfigId: string
  configKey: string
  accessKey: string
  secretKey: string
  bucketName: string
  endpoint: string
  https: string
}

export interface OssItem {
  ossId: string
  fileName: string
  originalName: string
  fileSuffix: string
  url: string
  fileSize: string
  service: string
  createBy: string
  createTime: string
}

export interface KbDocument {
  docId: string
  originalName: string
  fileSuffix: string
  fileSize: string
  chunkCount: number
  createBy: string
  createTime: string
}

export interface KbChunk {
  chunkId: string
  chunkIndex: number
  content: string
}

export interface KbChunkPage {
  docId: string
  originalName: string
  total: number
  page: number
  size: number
  chunks: KbChunk[]
}

export interface ConsoleDay {
  day: string
  sessions: string
  tokens: string
  inputTokens?: string
  outputTokens?: string
  cacheHitTokens?: string
  followUps?: string
}

export interface ConsoleType {
  type: string
  count: string
}

export interface ConsoleDocument {
  originalName: string
  fileSuffix: string
  fileSize: string
  chunkCount: string
}

export interface ChatFollowUp {
  followUpId: string
  memoryId: string
  contactName: string
  phone: string
  question: string
  status: string
  createTime: string
}

export interface ConsoleOverview {
  serverTime: string
  chunkCount: string
  todaySessionCount: string
  tokenCount: string
  documentCount: string
  fileCount: string
  fileBytes: string
  userCount: string
  sessionCount: string
  questionCount: string
  followUpCount?: string
  todayFollowUpCount?: string
  inputTokenCount?: string
  outputTokenCount?: string
  cacheHitTokenCount?: string
  todayTokenCount?: string
  todayInputTokenCount?: string
  todayOutputTokenCount?: string
  todayCacheHitTokenCount?: string
  weekTokenCount?: string
  weekInputTokenCount?: string
  weekOutputTokenCount?: string
  weekCacheHitTokenCount?: string
  monthTokenCount?: string
  monthInputTokenCount?: string
  monthOutputTokenCount?: string
  monthCacheHitTokenCount?: string
  recentDays?: ConsoleDay[]
  documentTypes?: ConsoleType[]
  documents?: ConsoleDocument[]
}

export interface MenuPayload {
  menuName: string
  parentId: string
  orderNum: number
  path: string
  component: string
  menuType: string
  visible: string
  status: string
  perms: string
}

export interface DictTypeItem {
  dictId: string
  dictName: string
  dictType: string
  status: string
  remark: string
  createTime: string
}

export interface DictDataItem {
  dictCode: string
  dictSort: number
  dictLabel: string
  dictValue: string
  dictType: string
  status: string
  remark: string
}

export interface DictTypePayload {
  dictName: string
  dictType: string
  status: string
  remark: string
}

export interface DictDataPayload {
  dictSort: number
  dictLabel: string
  dictValue: string
  dictType: string
  status: string
  remark: string
}

export interface ConfigItem {
  configId: string
  configName: string
  configKey: string
  configValue: string
  configType: string
  /** 显示顺序，越小越靠前 */
  configSort: number
  remark: string
  createTime: string
}

export interface ConfigPayload {
  configName: string
  configKey: string
  configValue: string
  /** 显示顺序，越小越靠前 */
  configSort: number
  remark: string
}
