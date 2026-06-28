import http from './http'

export function fetchSmsProviders() {
  return http.get('/admin/sms/providers')
}

export function fetchSmsTemplates() {
  return http.get('/admin/sms/templates')
}

export function addSmsProvider(templateId) {
  return http.post('/admin/sms/providers', { templateId })
}

export function removeSmsProvider(provider) {
  return http.delete(`/admin/sms/providers/${provider}`)
}

export function fetchSmsProviderConfig(provider) {
  return http.get(`/admin/sms/providers/${provider}/config`)
}

export function saveSmsProviderConfig(provider, config) {
  return http.post(`/admin/sms/providers/${provider}/config`, config)
}

export function switchSmsProvider(provider) {
  return http.put('/admin/sms/providers/active', { provider })
}

export function testSmsSend(phone, provider) {
  return http.post('/admin/sms/providers/test', { phone, provider })
}

export function fetchPlatformConfigs(groupKey) {
  return http.get(`/admin/platform/configs/${groupKey}`)
}

export function savePlatformConfigs(groupKey, payload) {
  return http.put(`/admin/platform/configs/${groupKey}`, payload)
}
