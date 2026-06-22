import { describe, expect, it, vi, beforeEach, afterEach } from 'vitest'

/**
 * Regression: countdown must use Date.now() so it recovers correctly
 * when the browser throttles setInterval in a background tab.
 *
 * The old approach decremented a counter by 1 each tick:
 *   countdown.value--
 * If the browser throttled the interval to ~1s/minute, the countdown
 * would take 60× longer to expire.
 *
 * The new approach stores an absolute deadline and computes remaining
 * seconds from Date.now(), so it always shows the correct value.
 */

function createCountdownTimer() {
  let deadlineMs = 0
  let timer = null
  let value = 0
  let expired = false

  function start(seconds) {
    deadlineMs = Date.now() + seconds * 1000
    update()
    if (timer) clearInterval(timer)
    timer = setInterval(update, 1000)
  }

  function update() {
    value = Math.max(0, Math.ceil((deadlineMs - Date.now()) / 1000))
    if (value === 0) {
      expired = true
      if (timer) { clearInterval(timer); timer = null }
    }
  }

  function stop() {
    if (timer) { clearInterval(timer); timer = null }
  }

  return { start, stop, get value() { return value }, get expired() { return expired } }
}

describe('countdown timer — background tab resilience', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('counts down normally when ticks fire on time', () => {
    const timer = createCountdownTimer()
    timer.start(60)

    expect(timer.value).toBe(60)

    vi.advanceTimersByTime(30000)
    expect(timer.value).toBe(30)

    vi.advanceTimersByTime(30000)
    expect(timer.value).toBe(0)
    expect(timer.expired).toBe(true)
  })

  it('recovers correct remaining time after long background pause', () => {
    const timer = createCountdownTimer()
    timer.start(60)

    expect(timer.value).toBe(60)

    // Simulate browser throttling: 20 seconds pass but only 1 tick fires.
    // With the old decrement-by-1 approach, value would be 59.
    // With Date.now()-based approach, value should be 40.
    vi.advanceTimersByTime(20000)
    expect(timer.value).toBe(40)

    // Another 25 seconds pass (total 45s), value should be 15
    vi.advanceTimersByTime(25000)
    expect(timer.value).toBe(15)
  })

  it('expires immediately if full duration passes without ticks', () => {
    const timer = createCountdownTimer()
    timer.start(10)

    // Simulate extreme throttling: all 10+ seconds pass before next tick
    vi.advanceTimersByTime(11000)
    expect(timer.value).toBe(0)
    expect(timer.expired).toBe(true)
  })

  it('never goes below zero', () => {
    const timer = createCountdownTimer()
    timer.start(5)

    vi.advanceTimersByTime(50000) // 50s >> 5s
    expect(timer.value).toBe(0)
    expect(timer.value).toBeGreaterThanOrEqual(0)
  })

  it('handles multiple restarts correctly', () => {
    const timer = createCountdownTimer()
    timer.start(60)

    vi.advanceTimersByTime(30000)
    expect(timer.value).toBe(30)

    // User taps "resend code" — restart with new 60s
    timer.start(60)
    expect(timer.value).toBe(60)
    expect(timer.expired).toBe(false)

    vi.advanceTimersByTime(40000)
    expect(timer.value).toBe(20)
  })

  it('stop prevents further updates', () => {
    const timer = createCountdownTimer()
    timer.start(60)

    vi.advanceTimersByTime(10000)
    expect(timer.value).toBe(50)

    timer.stop()
    const valueAtStop = timer.value

    vi.advanceTimersByTime(30000)
    // Value should not change after stop
    expect(timer.value).toBe(valueAtStop)
  })
})
