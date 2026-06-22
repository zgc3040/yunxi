import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useAuthStore } from './auth'

describe('auth store', () => {
  beforeEach(() => {
    sessionStorage.clear()
    localStorage.clear()
    setActivePinia(createPinia())
  })

  it('recovers from a corrupted cached user', () => {
    sessionStorage.setItem('yunxi_user', '{broken-json')

    const store = useAuthStore()

    expect(store.user).toBeNull()
    expect(store.isAuthenticated).toBe(false)
    expect(sessionStorage.getItem('yunxi_user')).toBeNull()
  })

  it('persists user state without persisting the bearer token', () => {
    const store = useAuthStore()

    store.setSession('sensitive-token', { id: 7, nickname: '云溪' })

    expect(store.isAuthenticated).toBe(true)
    expect(JSON.parse(sessionStorage.getItem('yunxi_user'))).toEqual({ id: 7, nickname: '云溪' })
    expect(sessionStorage.getItem('yunxi_token')).toBeNull()
    expect(localStorage.getItem('yunxi_token')).toBeNull()
  })

  it('clears current and legacy session storage', () => {
    const store = useAuthStore()
    store.setSession(null, { id: 7 })
    sessionStorage.setItem('yunxi_token', 'legacy')
    localStorage.setItem('yunxi_token', 'legacy')

    store.clearSession()

    expect(store.user).toBeNull()
    expect(sessionStorage.length).toBe(0)
    expect(localStorage.getItem('yunxi_token')).toBeNull()
  })
})
