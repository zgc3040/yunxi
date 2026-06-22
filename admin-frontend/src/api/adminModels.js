import http from './http'

export function fetchAdminModels(params = {}) {
  return http.get('/admin/models', { params })
}

export function createAdminModel(payload) {
  return http.post('/admin/models', payload)
}

export function updateAdminModel(id, payload) {
  return http.put(`/admin/models/${id}`, payload)
}

export function deleteAdminModel(id) {
  return http.delete(`/admin/models/${id}`)
}

export function testAdminModel(id) {
  return http.post(`/admin/models/${id}/test`)
}
