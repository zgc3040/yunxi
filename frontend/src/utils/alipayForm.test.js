import { describe, expect, it } from 'vitest'
import { createAlipayPaymentForm } from './alipayForm'

describe('createAlipayPaymentForm', () => {
  it('rebuilds a trusted Alipay gateway form', () => {
    const form = createAlipayPaymentForm(`
      <form method="post" action="https://openapi.alipay.com/gateway.do?charset=UTF-8">
        <input type="hidden" name="app_id" value="123" />
        <input type="hidden" name="sign" value="signed-value" />
        <script>throw new Error('must not execute')</script>
      </form>
    `)

    expect(form.method).toBe('post')
    expect(form.action).toBe('https://openapi.alipay.com/gateway.do?charset=UTF-8')
    expect(form.elements.namedItem('app_id').value).toBe('123')
    expect(form.querySelector('script')).toBeNull()
  })

  it('rejects a form that posts outside the Alipay gateway', () => {
    expect(() => createAlipayPaymentForm(
      '<form action="https://example.com/gateway.do"><input name="sign" value="x"></form>',
    )).toThrow('支付宝支付地址无效')
  })

  it('rejects a form without payment parameters', () => {
    expect(() => createAlipayPaymentForm(
      '<form action="https://openapi.alipay.com/gateway.do"></form>',
    )).toThrow('支付宝支付表单参数为空')
  })
})
