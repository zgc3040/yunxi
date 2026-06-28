import http from './http'

export function fetchIpBans(params = {}) {
  return http.get('/admin/ip-bans', { params })
}

export function searchIpBans(ip) {
  return http.get('/admin/ip-bans/search', { params: { ip } })
}

export function fetchIpBanStats() {
  return http.get('/admin/ip-bans/stats')
}

export function banIp(ip, reason) {
  return http.post('/admin/ip-bans/ban', { ip, reason })
}

export function unbanIp(ip) {
  return http.post('/admin/ip-bans/unban', { ip })
}

export function deleteIpBan(id) {
  return http.delete(`/admin/ip-bans/${id}`)
}
