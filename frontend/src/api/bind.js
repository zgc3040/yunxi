import http from './http'

export function createBindQrCode(roleKey) {
  return http.post('/user/bind/qrcode', { roleKey })
}

export function fetchBindStatus(sceneId) {
  return http.get('/user/bind/status', {
    params: { sceneId, _: Date.now() },
    headers: { 'Cache-Control': 'no-cache' },
  })
}
