import http from './http'

export function fetchHomeCards() {
  return http.get('/admin/home-cards')
}

export function createHomeCard(payload) {
  return http.post('/admin/home-cards', payload)
}

export function updateHomeCard(id, payload) {
  return http.put(`/admin/home-cards/${id}`, payload)
}

export function updateHomeCardEnabled(id, enabled) {
  return http.put(`/admin/home-cards/${id}/enabled`, { enabled })
}

export function deleteHomeCard(id) {
  return http.delete(`/admin/home-cards/${id}`)
}
