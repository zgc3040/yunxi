import http from './http'

export function getActiveAnnouncement() {
  return http.get('/announcements/active')
}
