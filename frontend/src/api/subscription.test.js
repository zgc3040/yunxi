import { afterEach, describe, expect, it, vi } from 'vitest'

import http from './http'
import { queryAlipayOrderStatus, queryWxPayOrderStatus } from './subscription'

describe('payment status polling', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it.each([
    [queryAlipayOrderStatus, '/user/payment/alipay/order-status'],
    [queryWxPayOrderStatus, '/user/payment/wxpay/order-status'],
  ])('prevents cached order status responses', async (queryStatus, expectedUrl) => {
    vi.spyOn(Date, 'now').mockReturnValue(123456789)
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: { payStatus: 'PENDING' } })

    await queryStatus('ORDER-1')

    expect(get).toHaveBeenCalledWith(expectedUrl, {
      params: {
        outTradeNo: 'ORDER-1',
        _: 123456789,
      },
      headers: {
        'Cache-Control': 'no-cache',
      },
    })
  })
})
