const ALIPAY_GATEWAYS = new Set([
  'https://openapi.alipay.com',
  'https://openapi-sandbox.dl.alipaydev.com',
])

export function createAlipayPaymentForm(formHtml, baseUrl = window.location.href) {
  const template = document.createElement('template')
  template.innerHTML = String(formHtml || '').trim()

  const sourceForm = template.content.querySelector('form')
  if (!sourceForm) throw new Error('支付宝支付表单不存在')

  const actionValue = sourceForm.getAttribute('action')
  const action = new URL(actionValue || '', baseUrl)
  if (!ALIPAY_GATEWAYS.has(action.origin) || action.pathname !== '/gateway.do') {
    throw new Error(`支付宝支付地址无效：${action.origin}${action.pathname}`)
  }

  const form = document.createElement('form')
  form.method = 'POST'
  form.action = action.toString()
  form.acceptCharset = 'UTF-8'
  form.style.display = 'none'

  sourceForm.querySelectorAll('input[name]').forEach((sourceInput) => {
    const input = document.createElement('input')
    input.type = 'hidden'
    input.name = sourceInput.name
    input.value = sourceInput.value
    form.appendChild(input)
  })

  if (!form.elements.length) throw new Error('支付宝支付表单参数为空')
  return form
}

export function submitAlipayPaymentForm(formHtml) {
  const form = createAlipayPaymentForm(formHtml)
  document.body.appendChild(form)
  HTMLFormElement.prototype.submit.call(form)
}
