import { onMounted, onUnmounted, ref, computed, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchAdminRoles, fetchPendingRoleReviews } from '../api/adminRoles'
import { fetchAdminUsers, fetchMemberCount, fetchNewUsersToday } from '../api/adminUsers'
import { fetchAdminOrders, fetchOrderStats } from '../api/adminOrders'
import { fetchAuditLogs } from '../api/adminAudit'
import { fetchChatMonitorStats } from '../api/adminMonitor'
import { resolveApiError } from '../api/http'

export function useAdminDashboardPage() {
  const loading = ref(false)
  const dataReady = ref(false)
  const userTotal = ref(0)
  const memberTotal = ref(0)
  const platformRoles = ref(0)
  const userRoles = ref(0)
  const newUsersToday = ref(0)
  const orderStats = reactive({ totalOrders: 0, paidOrders: 0, totalRevenue: 0, todayOrders: 0, todayRevenue: 0, totalTokenUsed: 0 })
  const recentOrders = ref([])
  const recentAudits = ref([])

  // Animated display values
  const display = reactive({ users: 0, members: 0, newToday: 0, pRoles: 0, uRoles: 0, tokenUsed: 0 })

  // Live clock
  const clock = ref('')
  const greeting = ref('')
  let clockTimer = null
  let activeAnimFrames = []

  function updateClock() {
    const now = new Date()
    const h = now.getHours()
    const pad = (n) => String(n).padStart(2, '0')
    clock.value = `${pad(h)}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    if (h < 6) greeting.value = '夜深了，注意休息'
    else if (h < 12) greeting.value = '早上好'
    else if (h < 14) greeting.value = '中午好'
    else if (h < 18) greeting.value = '下午好'
    else greeting.value = '晚上好'
  }

  const memberRate = computed(() => {
    if (!userTotal.value) return 0
    return Math.round((memberTotal.value / userTotal.value) * 100)
  })

  // SVG donut
  const donutR = 42
  const donutC = 2 * Math.PI * donutR
  const donutOffset = computed(() => donutC - (donutC * memberRate.value) / 100)

  // SVG sparkline generator
  function sparklinePath(values, w = 120, h = 36) {
    if (!values.length) return ''
    const max = Math.max(...values, 1)
    const step = w / Math.max(values.length - 1, 1)
    return values.map((v, i) => `${i === 0 ? 'M' : 'L'}${(i * step).toFixed(1)},${(h - (v / max) * (h - 4) - 2).toFixed(1)}`).join(' ')
  }

  function sparklineArea(values, w = 120, h = 36) {
    const line = sparklinePath(values, w, h)
    if (!line) return ''
    const step = w / Math.max(values.length - 1, 1)
    const lastX = ((values.length - 1) * step).toFixed(1)
    return `${line} L${lastX},${h} L0,${h} Z`
  }

  // Real sparkline data (populated from backend trend endpoints)
  const sparkData = reactive({
    users: [0, 0, 0, 0, 0, 0, 0],
    members: [0, 0, 0, 0, 0, 0, 0],
    roles: [3, 3, 4, 4, 5, 5, 5],
  })

  function formatTime(dateStr) {
    if (!dateStr) return '-'
    const d = new Date(dateStr)
    const pad = (n) => String(n).padStart(2, '0')
    return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  }

  function formatAmount(v) { return Number(v || 0).toFixed(2) }

  function formatTokenCount(v) {
    const n = Number(v || 0)
    if (n >= 10000000) return (n / 10000000).toFixed(1) + '千万'
    if (n >= 10000) return (n / 10000).toFixed(1) + '万'
    return n.toLocaleString()
  }

  const payStatusMap = { PAID: '已支付', PENDING: '待支付' }
  const auditResultMap = { pass: '通过', warn: '警告', block: '拦截' }
  const auditResultType = { pass: 'success', warn: 'warning', block: 'danger' }
  const contentTypeLabel = { text: '文本', image: '图片', video: '视频', voice: '语音', ai_response: 'AI回复' }

  async function loadDashboard() {
    loading.value = true
    try {
      const [roles, reviews, users, mc, nt, os, orders, audits, monitor] = await Promise.all([
        fetchAdminRoles({ page: 1, pageSize: 1 }),
        fetchPendingRoleReviews({ page: 1, pageSize: 1 }),
        fetchAdminUsers({ page: 1, pageSize: 1 }),
        fetchMemberCount(),
        fetchNewUsersToday(),
        fetchOrderStats(),
        fetchAdminOrders({ page: 1, pageSize: 8 }),
        fetchAuditLogs({ offset: 0, limit: 8 }),
        fetchChatMonitorStats().catch(() => ({ data: {} })),
      ])
      platformRoles.value = roles.data.total
      userRoles.value = reviews.data.total
      userTotal.value = users.data.total
      memberTotal.value = mc.data.count
      newUsersToday.value = nt.data.count
      Object.assign(orderStats, os.data)
      recentOrders.value = orders.data.items || []
      recentAudits.value = audits.data.items || []

      // Populate sparkline from real trend data
      const monitorData = monitor.data || {}
      if (monitorData.userTrendDaily && monitorData.userTrendDaily.length) {
        sparkData.users = monitorData.userTrendDaily.map(p => p.count)
      }
      if (monitorData.orderTrendDaily && monitorData.orderTrendDaily.length) {
        sparkData.members = monitorData.orderTrendDaily.map(p => p.orders)
      }

      // Animate counters
      dataReady.value = true
      animateNum('users', userTotal.value)
      animateNum('members', memberTotal.value)
      animateNum('newToday', newUsersToday.value)
      animateNum('pRoles', platformRoles.value)
      animateNum('uRoles', userRoles.value)
      animateNum('tokenUsed', orderStats.totalTokenUsed)
    } catch (error) {
      ElMessage.error(resolveApiError(error, '仪表盘数据加载失败'))
    } finally {
      loading.value = false
    }
  }

  function animateNum(key, end) {
    const start = display[key]
    const diff = end - start
    if (diff === 0) return
    const dur = 1000
    const t0 = performance.now()
    let frameId = null
    function tick(now) {
      const p = Math.min((now - t0) / dur, 1)
      const ease = 1 - Math.pow(1 - p, 3)
      display[key] = Math.round(start + diff * ease)
      if (p < 1) frameId = requestAnimationFrame(tick)
    }
    frameId = requestAnimationFrame(tick)
    activeAnimFrames.push(frameId)
  }

  onMounted(() => {
    updateClock()
    clockTimer = setInterval(updateClock, 1000)
    loadDashboard()
  })

  onUnmounted(() => {
    if (clockTimer) clearInterval(clockTimer)
    activeAnimFrames.forEach((id) => cancelAnimationFrame(id))
    activeAnimFrames = []
  })

  return {
    loading, dataReady, userTotal, memberTotal, platformRoles, userRoles, newUsersToday, orderStats, recentOrders, recentAudits, display, clock, greeting, memberRate, donutR, donutC, donutOffset, sparkData, sparklinePath, sparklineArea, formatTime, formatAmount, formatTokenCount, payStatusMap, auditResultMap, auditResultType, contentTypeLabel
  }
}
