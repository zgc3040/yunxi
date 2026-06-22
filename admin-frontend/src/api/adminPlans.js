import http from './http'

export function fetchAdminPlans(params = {}) {
  return http.get('/admin/plans', { params })
}

export function createAdminPlan(payload) {
  return http.post('/admin/plans', payload)
}

export function updateAdminPlan(id, payload) {
  return http.put(`/admin/plans/${id}`, payload)
}

export function updateAdminPlanStatus(id, enabled) {
  return http.put(`/admin/plans/${id}/enabled`, { enabled })
}

export function deleteAdminPlan(id) {
  return http.delete(`/admin/plans/${id}`)
}
