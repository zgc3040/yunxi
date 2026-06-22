import { onUnmounted, ref } from 'vue'
import { fetchCurrentQuota } from '../api/auth'

export function useQuotaRefresh({ isLoggedIn, activeTab, errorMessage = '额度加载失败' } = {}) {
  const quota = ref(null)
  const quotaPercent = ref(0)
  let timer = null

  let refreshGeneration = 0
  let inFlightGeneration = null
  async function loadQuota() {
    const generation = refreshGeneration
    if (!isLoggedIn.value || inFlightGeneration === generation) return
    inFlightGeneration = generation
    try {
      const response = await fetchCurrentQuota()
      if (generation !== refreshGeneration || !isLoggedIn.value) return
      quota.value = response.data
      quotaPercent.value = response.data?.remainingPercent ?? 0
    } catch (error) {
      // silently fail - quota refresh is background
    } finally {
      if (inFlightGeneration === generation) inFlightGeneration = null
    }
  }

  function startRefresh() {
    stopRefresh()
    if (!isLoggedIn.value || activeTab.value !== 'me') {
      if (!isLoggedIn.value) {
        quota.value = null
        quotaPercent.value = 0
      }
      return
    }
    loadQuota()
    timer = window.setInterval(loadQuota, 15000)
  }

  function stopRefresh() {
    if (timer) { window.clearInterval(timer); timer = null }
    refreshGeneration += 1
  }

  onUnmounted(stopRefresh)

  return { quota, quotaPercent, loadQuota, startRefresh, stopRefresh }
}
