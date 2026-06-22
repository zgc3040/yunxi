import http from './http'

export function fetchAdminRoles(params = {}) {
  return http.get('/admin/roles', { params })
}

export function createAdminRole(payload) {
  return http.post('/admin/roles', payload)
}

export function updateAdminRole(roleId, payload) {
  return http.put(`/admin/roles/${roleId}`, payload)
}

export function updateAdminRoleStatus(roleId, enabled) {
  return http.put(`/admin/roles/${roleId}/status`, null, { params: { enabled } })
}

export function deleteAdminRole(roleId) {
  return http.delete(`/admin/roles/${roleId}`)
}

export function fetchPendingRoleReviews(params = {}) {
  return http.get('/admin/roles/reviews', { params })
}

export function reviewAdminRole(roleId, payload) {
  return http.post(`/admin/roles/${roleId}/review`, payload)
}

export function uploadRoleAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return http.post('/admin/roles/avatar/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
