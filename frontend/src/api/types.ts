export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
}

export interface MenuNode {
  menuId: number
  menuName: string
  parentId: number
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
  userId: number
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

export interface UserItem {
  userId: number
  userName: string
  nickName: string
  status: string
  remark: string
  roleIds: number[]
  roleNames: string[]
}

export interface RoleOption {
  roleId: number
  roleName: string
}

export interface RoleItem {
  roleId: number
  roleName: string
  roleKey: string
  roleSort: number
  status: string
  remark: string
  menuIds: number[]
}

export interface UserPayload {
  userName: string
  nickName: string
  password?: string
  status: string
  remark: string
  roleIds: number[]
}

export interface RolePayload {
  roleName: string
  roleKey: string
  roleSort: number
  status: string
  remark: string
  menuIds: number[]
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
  ossConfigId: number
  configKey: string
  accessKey: string
  secretKey: string
  bucketName: string
  endpoint: string
  https: string
}

export interface OssItem {
  ossId: number
  fileName: string
  originalName: string
  fileSuffix: string
  url: string
  fileSize: number
  service: string
  createBy: string
  createTime: string
}

export interface MenuPayload {
  menuName: string
  parentId: number
  orderNum: number
  path: string
  component: string
  menuType: string
  visible: string
  status: string
  perms: string
}
