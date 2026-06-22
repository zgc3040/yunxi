import http from './http'

export function adminLogin(username, password) {
  return http.post('/admin/auth/login', { username, password })
}

export function fetchCurrentAdmin({ silent = false } = {}) {
  return http.get('/admin/auth/me', { skipAuthRedirect: silent })
}

export function updateAdminAccountSecurity(payload) {
  return http.post('/admin/auth/account-security', payload)
}

export function adminLogout() {
  return http.post('/admin/auth/logout')
}
