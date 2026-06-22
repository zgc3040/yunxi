import http from './http'

export function fetchChatMonitorStats() {
  return http.get('/admin/chat-monitor/stats')
}
