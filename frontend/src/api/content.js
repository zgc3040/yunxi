import http from './http'

export function fetchPublicContent(type) {
  return http.get(`/public/content/${type}`)
}

export function fetchPublicContentConfig(configKey) {
  return http.get(`/public/content/config/${configKey}`)
}

export function fetchCustomerService() {
  return http.get('/public/content/customer-service')
}

export function fetchHomeCards() {
  return http.get('/public/content/home-cards')
}
