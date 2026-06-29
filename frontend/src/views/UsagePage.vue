<script setup>
import '../css/usage.css'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchCurrentQuota } from '../api/auth'
import { fetchMonthlyRefreshInfo } from '../api/subscription'
import { resolveApiError } from '../api/http'

const router = useRouter()
const loading = ref(false)
const quota = ref(null)
const monthlyRefresh = ref({ enabled: false, refreshAmount: 0 })
let loadGeneration = 0

const quotaPercent = computed(() => quota.value?.remainingPercent ?? 0)
const membershipStatus = computed(() => quota.value?.membershipStatus || '非会员')
const membershipExpireAt = computed(() => quota.value?.membershipExpireAt || null)
const isMember = computed(() => membershipStatus.value !== '非会员')

const barColor = computed(() => {
  const p = quotaPercent.value
  if (p > 50) return 'linear-gradient(90deg, #23966f, #4da3ff)'
  if (p > 20) return 'linear-gradient(90deg, #e6a23c, #f5a623)'
  return 'linear-gradient(90deg, #e6574a, #f44336)'
})

const percentColor = computed(() => {
  const p = quotaPercent.value
  if (p > 50) return '#23966f'
  if (p > 20) return '#e6a23c'
  return '#f44336'
})

function goBack() {
  router.push({ name: 'me' })
}

function goSubscribe() {
  router.push({ name: 'subscribe' })
}

function formatToken(value) {
  if (value == null) return '-'
  if (value >= 10000) return `${(value / 10000).toFixed(1)}万`
  if (value >= 1000) return `${(value / 1000).toFixed(1)}千`
  return String(value)
}

function formatDate(dateStr) {
  if (!dateStr) return null
  const d = new Date(dateStr)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hour = String(d.getHours()).padStart(2, '0')
  const minute = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}`
}

function formatExpireTime(dateStr) {
  const formatted = formatDate(dateStr)
  return formatted || '长期有效'
}

async function loadPageData() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const [quotaRes, monthlyRes] = await Promise.all([
      fetchCurrentQuota(),
      fetchMonthlyRefreshInfo(),
    ])
    if (generation !== loadGeneration) return
    quota.value = quotaRes.data
    monthlyRefresh.value = monthlyRes.data
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

onMounted(loadPageData)
</script>

<template>
  <main v-loading="loading" class="app-page usage-page mobile-shell">
    <button class="usage-back" type="button" @click="goBack">‹</button>

    <section class="usage-hero">
      <h1>用量进度</h1>
    </section>

    <!-- 本月用量卡片 -->
    <section class="usage-card usage-monthly-card">
      <div class="usage-card-header">
        <span class="usage-card-label">本月用量</span>
      </div>

      <div class="usage-monthly-main">
        <div class="usage-monthly-numbers">
          <div class="usage-monthly-used">
            <span>额度剩余</span>
            <strong>{{ quotaPercent }}%</strong>
          </div>
        </div>
        <div class="usage-monthly-bar-wrap">
          <div class="usage-monthly-bar">
            <div
              class="usage-monthly-bar-fill"
              :style="{ width: `${quotaPercent}%`, background: barColor }"
            />
          </div>
          <span class="usage-monthly-percent" :style="{ color: percentColor }">{{ quotaPercent }}%</span>
        </div>
      </div>

      <div v-if="monthlyRefresh.enabled" class="usage-monthly-refresh">
        <span>每月自动刷新 +{{ formatToken(monthlyRefresh.refreshAmount) }}</span>
      </div>
    </section>

    <!-- 订阅信息卡片 -->
    <section class="usage-card usage-sub-card">
      <div class="usage-sub-title-row">
        <h2 class="usage-sub-title">订阅信息</h2>
        <span class="usage-sub-badge" :class="{ 'badge-member': isMember }">{{ membershipStatus }}</span>
      </div>

      <div class="usage-sub-actions">
        <button class="usage-sub-btn" type="button" @click="goSubscribe">升级</button>
        <button class="usage-sub-btn" type="button" @click="goSubscribe">续期</button>
      </div>

      <div class="usage-sub-expire">
        <span class="usage-sub-expire-label">到期时间</span>
        <strong class="usage-sub-expire-value">{{ formatExpireTime(membershipExpireAt) }}</strong>
      </div>

      <p class="usage-sub-desc">用量以当前套餐规则为准，若有后台额外赠送会自动计入比例。</p>
    </section>
  </main>
</template>
