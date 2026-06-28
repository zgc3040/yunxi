import { defineStore } from 'pinia'

const USER_KEY = 'yunxi_admin_user'

function sanitizeUser(user) {
  if (!user) return null
  const { phone, ...safe } = user
  return safe
}

function readStoredUser() {
  try {
    return JSON.parse(sessionStorage.getItem(USER_KEY) || 'null')
  } catch {
    sessionStorage.removeItem(USER_KEY)
    return null
  }
}

export function clearStoredAdminSession() {
  sessionStorage.removeItem('yunxi_admin_authenticated')
  sessionStorage.removeItem(USER_KEY)
  sessionStorage.removeItem('yunxi_admin_token')
  localStorage.removeItem('yunxi_admin_token')
  localStorage.removeItem('yunxi_admin_user')
}

export const useAdminAuthStore = defineStore('adminAuth', {
  state: () => ({
    user: readStoredUser(),
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.user),
  },
  actions: {
    setSession(_token, user) {
      this.user = user
      sessionStorage.setItem('yunxi_admin_authenticated', '1')
      sessionStorage.setItem(USER_KEY, JSON.stringify(sanitizeUser(user)))
      sessionStorage.removeItem('yunxi_admin_token')
      localStorage.removeItem('yunxi_admin_token')
    },
    clearSession() {
      this.user = null
      clearStoredAdminSession()
    },
  },
})
