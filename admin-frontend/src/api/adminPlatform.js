import http from './http'

export function fetchPlatformConfigs(groupKey) {
  return http.get(`/admin/platform/configs/${groupKey}`)
}

export function savePlatformConfigs(groupKey, payload) {
  return http.put(`/admin/platform/configs/${groupKey}`, payload)
}

export function fetchAnnouncements() {
  return http.get('/admin/platform/announcements')
}

export function createAnnouncement(payload) {
  return http.post('/admin/platform/announcements', payload)
}

export function updateAnnouncement(id, payload) {
  return http.put(`/admin/platform/announcements/${id}`, payload)
}

export function updateAnnouncementEnabled(id, enabled) {
  return http.put(`/admin/platform/announcements/${id}/enabled`, { enabled })
}

export function deleteAnnouncement(id) {
  return http.delete(`/admin/platform/announcements/${id}`)
}
