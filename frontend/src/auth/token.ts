import { ref } from 'vue'

export const token = ref(localStorage.getItem('token') ?? '')

export function setToken(value: string) {
  token.value = value
  if (value) {
    localStorage.setItem('token', value)
  } else {
    localStorage.removeItem('token')
  }
}
