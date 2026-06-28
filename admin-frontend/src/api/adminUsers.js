import http from './http'

export function fetchAdminUsers(params = {}) {
  return http.get('/admin/users', { params })
}

export function fetchAdminUser(userId) {
  return http.get(`/admin/users/${userId}`)
}

export function updateAdminUser(userId, payload) {
  return http.put(`/admin/users/${userId}`, payload)
}

export function adjustUserQuota(userId, payload) {
  return http.post(`/admin/users/${userId}/quota-adjustments`, payload)
}

export function clearUserQuota(userId) {
  return http.post(`/admin/users/${userId}/quota-clear`)
}

export function deleteAdminUser(userId) {
  return http.delete(`/admin/users/${userId}`)
}

export function fetchQuotaAdjustLogs(params = {}) {
  return http.get('/admin/users/quota-adjustments', { params })
}

export function fetchQuotaAdjustLogStats() {
  return http.get('/admin/users/quota-adjustments/stats')
}

export function fetchQuotaDeductLogs(params = {}) {
  return http.get('/admin/users/quota-deductions', { params })
}

export function fetchQuotaDeductLogStats() {
  return http.get('/admin/users/quota-deductions/stats')
}

export function deleteQuotaAdjustLogs(ids) {
  return http.delete('/admin/users/quota-adjustments', { data: { ids } })
}

export function deleteQuotaDeductLogs(ids) {
  return http.delete('/admin/users/quota-deductions', { data: { ids } })
}

export function fetchMemberCount() {
  return http.get('/admin/users/member-count')
}

export function fetchNewUsersToday() {
  return http.get('/admin/users/new-users-today')
}
