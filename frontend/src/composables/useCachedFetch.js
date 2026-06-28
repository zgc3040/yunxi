import { ref } from 'vue'

/**
 * 通用数据缓存 composable
 * 先从 sessionStorage 返回缓存数据（秒开），同时后台请求最新数据。
 *
 * @param {Object} options
 * @param {string} options.key - sessionStorage 缓存 key
 * @param {Function} options.fetcher - 返回 Promise<response> 的请求函数，response.data 会被缓存
 * @param {number} [options.ttl=1800000] - 缓存过期时间（毫秒），默认 30 分钟
 * @param {boolean} [options.skip=false] - 是否跳过请求（未登录等场景）
 */
export function useCachedFetch({ key, fetcher, ttl = 30 * 60 * 1000, skip = false }) {
  const data = ref(null)
  const loading = ref(false)
  const isFromCache = ref(false)

  // 从缓存读取
  function readCache() {
    try {
      const raw = sessionStorage.getItem(key)
      if (!raw) return null
      const { value, expiresAt } = JSON.parse(raw)
      if (Date.now() > expiresAt) {
        sessionStorage.removeItem(key)
        return null
      }
      return value
    } catch {
      return null
    }
  }

  // 写入缓存
  function writeCache(value) {
    try {
      sessionStorage.setItem(key, JSON.stringify({ value, expiresAt: Date.now() + ttl }))
    } catch {
      // storage full, ignore
    }
  }

  // 主加载：先缓存后请求
  async function load() {
    if (skip) return

    // 1. 尝试缓存
    const cached = readCache()
    if (cached !== null) {
      data.value = cached
      isFromCache.value = true
    } else {
      loading.value = true
    }

    // 2. 后台请求最新数据
    try {
      const response = await fetcher()
      const fresh = response.data
      data.value = fresh
      writeCache(fresh)
      isFromCache.value = false
    } catch (err) {
      // 有缓存时静默，无缓存时抛出让调用方处理
      if (!data.value) throw err
    } finally {
      loading.value = false
    }
  }

  // 手动失效缓存
  function invalidate() {
    sessionStorage.removeItem(key)
  }

  return { data, loading, isFromCache, load, invalidate }
}
