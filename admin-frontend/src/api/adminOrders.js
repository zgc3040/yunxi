import http from './http'

export function fetchAdminOrders(params = {}) {
  return http.get('/admin/orders', { params })
}

export function deleteAdminOrders(ids) {
  return http.delete('/admin/orders', { data: { ids } })
}

export function clearPendingOrders() {
  return http.delete('/admin/orders/pending')
}

export function fetchOrderStats() {
  return http.get('/admin/orders/stats')
}
