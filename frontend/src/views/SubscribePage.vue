<script setup>
import '../css/subscribe.css'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { resolveApiError } from '../api/http'
import { fetchSubscriptionOrders, fetchSubscriptionPlans, fetchMonthlyRefreshInfo } from '../api/subscription'
import { useCachedFetch } from '../composables/useCachedFetch'

const router = useRouter()
const loading = ref(false)
const purchasing = ref(false)
const plansCache = useCachedFetch({ key: 'yunxi_plans', fetcher: fetchSubscriptionPlans, ttl: 30 * 60 * 1000 })
const plans = plansCache.data
const orders = ref([])
const monthlyRefresh = ref({ enabled: false, refreshAmount: 0 })
// Track which billing period is selected for each plan tier (keyed by plan name)
const tierBilling = reactive({})
const featureLabels = { text: '文本', image: '图片', voice: '语音', video: '视频' }

// Group DB records (3 tiers × 2 billing periods) into 3 tier cards
const tiers = computed(() => {
  if (!plans.value) return []
  const nameSet = [...new Set(plans.value.map((p) => p.name))]
  return nameSet.map((name) => {
    const monthly = plans.value.find((p) => p.name === name && p.billingPeriod === '月付')
    const yearly = plans.value.find((p) => p.name === name && p.billingPeriod === '年付')
    return { name, monthly, yearly }
  })
})

// The currently selected plan (considering billing period toggle per tier)
const selectedPlan = computed(() => {
  const firstTier = tiers.value[0]
  if (!firstTier) return null
  for (const tier of tiers.value) {
    const cycle = tierBilling[tier.name]
    const plan = cycle === '年付' ? tier.yearly : tier.monthly
    if (plan && plan.code === selectedPlanCode.value) return plan
  }
  return null
})

const selectedPlanCode = ref('')

function toggleBilling(tierName, cycle) {
  tierBilling[tierName] = cycle
  const tier = tiers.value.find((t) => t.name === tierName)
  if (!tier) return
  const plan = cycle === '年付' ? tier.yearly : tier.monthly
  if (plan) selectedPlanCode.value = plan.code
}

function getSelectedBilling(tierName) {
  return tierBilling[tierName] || '月付'
}

function getMonthlySaving(tier) {
  if (!tier.monthly || !tier.yearly) return ''
  const saving = tier.monthly.amount * 12 - tier.yearly.amount
  return saving > 0 ? `立省 ${Math.round(saving)} 元` : ''
}

function formatAmount(amount) {
  return Number(amount || 0).toFixed(2).replace(/\.00$/, '')
}

function parseFeatures(features) {
  if (!features) return ['text']
  return features.split(',').map((f) => f.trim()).filter(Boolean)
}

function formatTokenQuota(value) {
  if (value >= 10000) return `${Math.round(value / 10000)} 万 token`
  return `${value} token`
}

async function loadPageData() {
  // Plans from cache (instant if cached)
  if (plansCache.data.value && plansCache.data.value.length) {
    // 有缓存，后台静默刷新
    plansCache.load()
  } else {
    loading.value = true
    await plansCache.load()
    loading.value = false
  }
  // Orders and monthly refresh always fresh
  try {
    const [orderResponse, monthlyRefreshResponse] = await Promise.all([
      fetchSubscriptionOrders(),
      fetchMonthlyRefreshInfo(),
    ])
    orders.value = orderResponse.data
    monthlyRefresh.value = monthlyRefreshResponse.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '订阅信息加载失败'))
  }
  // Default: select recommended tier with monthly billing
  const recommendedTier = tiers.value.find((t) => t.monthly?.recommended || t.yearly?.recommended)
  if (recommendedTier) {
    const cycle = getSelectedBilling(recommendedTier.name)
    const plan = cycle === '年付' ? recommendedTier.yearly : recommendedTier.monthly
    selectedPlanCode.value = plan?.code || ''
  } else if (tiers.value[0]) {
    selectedPlanCode.value = tiers.value[0].monthly?.code || ''
  }
}

async function handlePurchase() {
  if (!selectedPlan.value) {
    ElMessage.warning('请选择套餐')
    return
  }
  router.push({ name: 'payment', query: { planCode: selectedPlan.value.code } })
}

function goBack() {
  router.push({ name: 'me' })
}

onMounted(loadPageData)
</script>

<template>
  <main class="app-page subscribe-page mobile-shell">
    <button class="subscribe-back" type="button" @click="goBack">‹</button>

    <section class="subscribe-hero">
      <h1>充值订阅</h1>
      <p>为微信里的 AI 角色补充额度，扣减和剩余比例会自动同步到个人中心。</p>
      <div v-if="monthlyRefresh.enabled" class="subscribe-monthly-refresh-card">
        <span>每月自动刷新</span>
        <strong>+{{ formatTokenQuota(monthlyRefresh.refreshAmount) }}/月</strong>
        <p>每月1号凌晨自动增加额度</p>
      </div>
    </section>

    <section class="subscribe-plans">
      <div v-for="tier in tiers" :key="tier.name" class="subscribe-tier-card">
        <div class="tier-header">
          <h2>{{ tier.name }}</h2>
          <p>{{ tier.monthly?.description || tier.yearly?.description }}</p>
          <div class="tier-feature-tags">
            <span v-for="f in parseFeatures(tier.monthly?.allowedFeatures || tier.yearly?.allowedFeatures)" :key="f" class="tier-feature-tag" :class="`tag-${f}`">{{ featureLabels[f] || f }}</span>
          </div>
        </div>
        <div class="tier-options">
          <button
            v-if="tier.monthly"
            type="button"
            class="tier-option-card monthly-option"
            :class="{ active: selectedPlanCode === tier.monthly.code }"
            @click="toggleBilling(tier.name, '月付')"
          >
            <span class="option-period">月付</span>
            <div class="option-price">
              <strong>¥{{ formatAmount(tier.monthly.amount) }}</strong><small>/ 月</small>
            </div>
            <span class="option-hint">按月续费，更灵活</span>
          </button>
          <button
            v-if="tier.yearly"
            type="button"
            class="tier-option-card yearly-option"
            :class="{ active: selectedPlanCode === tier.yearly.code }"
            @click="toggleBilling(tier.name, '年付')"
          >
            <div class="option-top-row">
              <span class="option-period">年付</span>
              <span v-if="getSelectedBilling(tier.name) === '年付'" class="yearly-badge">推荐年付</span>
            </div>
            <div class="option-price">
              <strong>¥{{ formatAmount(tier.yearly.amount) }}</strong><small>/ 年</small>
            </div>
            <div class="yearly-tags">
              <span class="yt-tag">折合每月 ¥{{ formatAmount(tier.yearly.amount / 12) }}</span>
              <span v-if="getMonthlySaving(tier)" class="yt-tag yt-tag-saving">{{ getMonthlySaving(tier) }}</span>
              <span class="yt-tag">约 {{ Math.round(tier.yearly.amount / tier.monthly.amount / 12 * 10) / 10 }} 折</span>
            </div>
            <span class="option-hint">折合每月 ¥{{ formatAmount(tier.yearly.amount / 12) }}，长期使用更省</span>
          </button>
        </div>
      </div>
    </section>

    <section class="subscribe-order-panel subscribe-paybar">
      <div>
        <span>{{ selectedPlan?.name || '请选择套餐' }}{{ selectedPlan?.billingPeriod ? ' · ' + selectedPlan.billingPeriod : '' }}</span>
        <strong v-if="selectedPlan">¥{{ formatAmount(selectedPlan.amount) }}{{ selectedPlan.billingPeriod === '年付' ? '/年' : '/月' }}</strong>
        <strong v-else>--</strong>
      </div>
      <el-button class="subscribe-pay-button" :loading="purchasing" @click="handlePurchase">
        立即开通
      </el-button>
    </section>

  </main>
</template>
