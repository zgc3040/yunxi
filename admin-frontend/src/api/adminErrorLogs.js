import http from './http'

export function fetchErrorLogs(params = {}) {
  return http.get('/admin/error-logs', { params })
}

export function fetchErrorLogStats() {
  return http.get('/admin/error-logs/stats')
}

export function clearErrorLogs() {
  return http.delete('/admin/error-logs')
}

export function fetchActiveModel() {
  return http.get('/admin/active-model')
}

export function switchActiveModel(modelKey) {
  return http.post('/admin/active-model/switch', { modelKey })
}

export function refreshModelPool() {
  return http.post('/admin/active-model/refresh')
}