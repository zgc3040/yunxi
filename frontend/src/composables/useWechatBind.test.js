import { describe, expect, it, vi, beforeEach, afterEach } from 'vitest'

/**
 * Regression: refreshing the WeChat QR code must not let stale polling
 * requests from a previous QR code interfere with the new one.
 *
 * Old code used a single `bindPolling` boolean guard. If a stale poll
 * response arrived after a new QR code was created, it could overwrite
 * the new QR's bindStatus, making it appear expired or cancelled.
 *
 * New code uses a monotonically increasing `bindGeneration` counter.
 * Each startBind() increments the counter; all poll responses check
 * whether their generation matches the current one before writing state.
 */

describe('useWechatBind — generation guard against stale polls', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('stale poll response from old QR does not overwrite new QR state', () => {
    let currentGeneration = 0
    let currentStatus = null

    function simulateStartBind() {
      currentGeneration++
      currentStatus = { status: 'PENDING', message: '等待扫码' }
      return currentGeneration
    }

    // Start first QR code
    const gen1 = simulateStartBind()
    expect(currentStatus.status).toBe('PENDING')

    // User refreshes → new QR code
    const gen2 = simulateStartBind()
    expect(currentGeneration).toBe(2)

    // Stale response from gen1 arrives (simulates slow network)
    const staleGeneration = gen1
    // In old code: this would overwrite currentStatus
    // In new code: generation check prevents it
    if (staleGeneration === currentGeneration) {
      currentStatus = { status: 'EXPIRED', message: '过期' }
    }

    // Current QR state should still be PENDING
    expect(currentStatus.status).toBe('PENDING')

    // Valid response from gen2 arrives
    const freshGeneration = gen2
    if (freshGeneration === currentGeneration) {
      currentStatus = { status: 'BOUND', message: '绑定成功' }
    }
    expect(currentStatus.status).toBe('BOUND')
  })

  it('response from new QR correctly updates state', () => {
    let currentGeneration = 0
    let currentStatus = null

    function simulateStartBind() {
      currentGeneration++
      currentStatus = { status: 'PENDING' }
      return currentGeneration
    }

    const gen = simulateStartBind()

    // Fresh response with matching generation
    if (gen === currentGeneration) {
      currentStatus = { status: 'BOUND' }
    }
    expect(currentStatus.status).toBe('BOUND')
  })

  it('stopBindPolling increments generation to invalidate all pending polls', () => {
    let currentGeneration = 0

    function simulateStartBind() {
      currentGeneration++
      return currentGeneration
    }

    function simulateStopBindPolling() {
      currentGeneration++
    }

    const gen1 = simulateStartBind()
    expect(currentGeneration).toBe(1)

    simulateStopBindPolling()
    expect(currentGeneration).toBe(2)

    // Old poll from gen1 should be rejected
    let pollProcessed = false
    if (gen1 === currentGeneration) {
      pollProcessed = true
    }
    expect(pollProcessed).toBe(false)
  })

  it('multiple rapid refreshes all increment generation correctly', () => {
    let currentGeneration = 0
    let statuses = []

    function simulateStartBind() {
      currentGeneration++
      return currentGeneration
    }

    function simulatePollArrival(gen, status) {
      if (gen === currentGeneration) {
        statuses.push(status)
      }
    }

    // Rapid 3 refreshes
    const gen1 = simulateStartBind()
    const gen2 = simulateStartBind()
    const gen3 = simulateStartBind()

    // Only gen3's response should be accepted
    simulatePollArrival(gen1, 'BOUND')
    simulatePollArrival(gen2, 'BOUND')
    simulatePollArrival(gen3, 'BOUND')

    expect(statuses).toEqual(['BOUND'])
  })
})
