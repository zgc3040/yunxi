import { describe, expect, it } from 'vitest'

import http from './http'

describe('HTTP authentication configuration', () => {
  it('uses cookies and the double-submit CSRF header', () => {
    expect(http.defaults.withCredentials).toBe(true)
    expect(http.defaults.xsrfCookieName).toBe('XSRF-TOKEN')
    expect(http.defaults.xsrfHeaderName).toBe('X-XSRF-TOKEN')
  })

  it('does not install a bearer-token request interceptor', () => {
    const handlers = http.interceptors.request.handlers.filter(Boolean)
    expect(handlers).toHaveLength(0)
  })
})
