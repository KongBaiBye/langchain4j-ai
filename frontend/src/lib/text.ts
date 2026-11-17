export function errorText(error: unknown, fallback: string) {
  return error instanceof Error && error.message ? error.message : fallback
}

export function formatSize(size: number | string) {
  const value = Number(size)
  if (!Number.isFinite(value) || value < 1024) {
    return `${Number.isFinite(value) ? value : 0} B`
  }
  if (value < 1024 * 1024) {
    return `${(value / 1024).toFixed(1)} KB`
  }
  return `${(value / 1024 / 1024).toFixed(1)} MB`
}

export function formatDateTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : ''
}

export function formatShortTime(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const pad = (part: number) => `${part}`.padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function menuTypeName(menuType: string) {
  if (menuType === 'M') {
    return '目录'
  }
  if (menuType === 'C') {
    return '菜单'
  }
  return '按钮'
}

export function statusName(status: string) {
  return status === '0' ? '正常' : '停用'
}
