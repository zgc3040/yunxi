import { defineStore } from 'pinia'

const USER_STORAGE_KEY = 'yunxi_user'

function sanitizeUser(user) {
  if (!user) return null
  const { role, ...safe } = user
  return safe
}

function readStoredUser() {
  try {
    return JSON.parse(sessionStorage.getItem(USER_STORAGE_KEY) || 'null')
  } catch {
    sessionStorage.removeItem(USER_STORAGE_KEY)
    return null
  }
}

export function clearStoredSession() {
  sessionStorage.removeItem('yunxi_authenticated')
  sessionStorage.removeItem(USER_STORAGE_KEY)
  sessionStorage.removeItem('yunxi_token')
  sessionStorage.removeItem('yunxi_session_validated')
  localStorage.removeItem('yunxi_token')
  localStorage.removeItem('yunxi_user')
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: readStoredUser(),
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.user),
  },
  actions: {
    setSession(_token, user) {
      this.user = user
      sessionStorage.setItem('yunxi_authenticated', '1')
      sessionStorage.setItem(USER_STORAGE_KEY, JSON.stringify(sanitizeUser(user)))
      sessionStorage.removeItem('yunxi_token')
      localStorage.removeItem('yunxi_token')
    },
    setUser(user) {
      this.user = user
      sessionStorage.setItem(USER_STORAGE_KEY, JSON.stringify(sanitizeUser(user)))
    },
    clearSession() {
      this.user = null
      clearStoredSession()
    },
  },
})
