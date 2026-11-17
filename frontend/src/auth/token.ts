import { ref } from 'vue'
import { safePath } from './path'

export const token = ref(localStorage.getItem('token') ?? '')

export function setToken(value: string) {
  token.value = value
  if (value) {
    localStorage.setItem('token', value)
  } else {
    localStorage.removeItem('token')
  }
}

export function expireLogin(message = '请先登录'): never {
  setToken('')
  if (!window.location.pathname.startsWith('/login')) {
    const next = safePath(`${window.location.pathname}${window.location.search}`, '/chat')
    window.location.assign(`/login?redirect=${encodeURIComponent(next)}`)
  }
  throw new Error(message)
}
