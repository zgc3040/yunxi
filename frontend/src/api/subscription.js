import http from './http'

export function fetchSubscriptionPlans() {
  return http.get('/user/subscriptions/plans')
}

export function fetchSubscriptionOrders() {
  return http.get('/user/subscriptions/orders')
}

export function fetchPaymentMethods() {
  return http.get('/user/payment/methods')
}

export function fetchMonthlyRefreshInfo() {
  return http.get('/user/subscriptions/monthly-refresh-info')
}

export function fetchPurchaseNotice() {
  return http.get('/user/subscriptions/purchase-notice')
}

export function createAlipayPayment(planCode, quitUrl, returnUrl) {
  return http.post('/user/payment/alipay/create', { planCode, quitUrl, returnUrl })
}

/**
 * Query order status after returning from Alipay.
 */
export function queryAlipayOrderStatus(outTradeNo) {
  return queryPaymentOrderStatus('/user/payment/alipay/order-status', outTradeNo)
}

/**
 * Create WeChat Pay H5 order and return h5_url for redirect.
 */
export function createWxPayPayment(planCode) {
  return http.post('/user/payment/wxpay/create', { planCode })
}

/**
 * Query WeChat Pay order status.
 */
export function queryWxPayOrderStatus(outTradeNo) {
  return queryPaymentOrderStatus('/user/payment/wxpay/order-status', outTradeNo)
}

function queryPaymentOrderStatus(url, outTradeNo) {
  return http.get(url, {
    params: { outTradeNo, _: Date.now() },
    headers: { 'Cache-Control': 'no-cache' },
  })
}
