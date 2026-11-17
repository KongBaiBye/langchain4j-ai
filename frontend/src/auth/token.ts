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
  const params = new URLSearchParams(window.location.search)
  if (!(window.location.pathname === '/chat' && params.get('login') === '1')) {
    const next = safePath(`${window.location.pathname}${window.location.search}`, '/chat')
    window.location.assign(`/chat?login=1&redirect=${encodeURIComponent(next)}`)
  }
  throw new Error(message)
}
