import http from './http'

export function fetchAuditLogs(params = {}) {
  return http.get('/admin/audit/logs', { params })
}

export function fetchSensitiveWords(params = {}) {
  return http.get('/admin/audit/sensitive-words', { params })
}

export function addSensitiveWord(word, category) {
  return http.post('/admin/audit/sensitive-words', { word, category })
}

export function deleteSensitiveWord(id) {
  return http.delete(`/admin/audit/sensitive-words/${id}`)
}

export function toggleSensitiveWord(id, enabled) {
  return http.put(`/admin/audit/sensitive-words/${id}/toggle`, { enabled })
}

export function deleteAuditLog(id) {
  return http.delete(`/admin/audit/logs/${id}`)
}

export function batchDeleteAuditLogs(ids) {
  return http.delete('/admin/audit/logs', { data: { ids } })
}
