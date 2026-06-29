<script setup>
import '../css/payment.css'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createAlipayPayment, createWxPayPayment, fetchPaymentMethods, fetchSubscriptionPlans, fetchPurchaseNotice } from '../api/subscription'
import { resolveApiError } from '../api/http'
import { useAuthStore } from '../stores/auth'
import { submitAlipayPaymentForm } from '../utils/alipayForm'
import { useCachedFetch } from '../composables/useCachedFetch'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const loading = ref(false)
const paying = ref(false)
const plansCache = useCachedFetch({ key: 'yunxi_plans', fetcher: fetchSubscriptionPlans, ttl: 30 * 60 * 1000 })
const plans = plansCache.data
const methods = ref([])
const selectedMethod = ref('')
const purchaseNotice = ref('')
const pendingAlipayFormHtml = ref('')
const showAlipayFallback = ref(false)
let alipayFallbackTimer = null
const PAYMENT_ORIGIN = import.meta.env.VITE_PAYMENT_ORIGIN || window.location.origin

const planCode = computed(() => String(route.query.planCode || ''))
const selectedPlan = computed(() => (plans.value || []).find((plan) => plan.code === planCode.value))
const enabledMethods = computed(() => methods.value.filter((method) => method.enabled))
const selectedPaymentMethod = computed(() => enabledMethods.value.find((method) => method.code === selectedMethod.value))

function formatAmount(amount) {
  return Number(amount || 0).toFixed(2).replace(/\.00$/, '')
}

function fallbackIcon(method) {
  return method.code === 'WECHAT' ? '微' : '支'
}

async function loadPageData() {
  // Plans from cache
  if (plansCache.data.value && plansCache.data.value.length) {
    plansCache.load()
  } else {
    loading.value = true
    await plansCache.load()
    loading.value = false
  }
  // Methods and notice always fresh
  try {
    const [methodResponse, noticeResponse] = await Promise.all([
      fetchPaymentMethods(),
      fetchPurchaseNotice(),
    ])
    methods.value = methodResponse.data
    purchaseNotice.value = noticeResponse.data || ''
    selectedMethod.value = enabledMethods.value[0]?.code || ''
    if (!selectedPlan.value) {
      ElMessage.warning('请选择需要开通的套餐')
      router.replace({ name: 'subscribe' })
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '支付信息加载失败'))
  }
}

async function confirmPayment() {
  if (!selectedPlan.value) {
    ElMessage.warning('请选择套餐')
    return
  }
  if (!selectedPaymentMethod.value) {
    ElMessage.warning('请选择支付方式')
    return
  }

  paying.value = true
  try {
    if (selectedPaymentMethod.value.code === 'ALIPAY') {
      await payWithAlipay()
    } else if (selectedPaymentMethod.value.code === 'WECHAT') {
      await payWithWechat()
    }
  } catch (error) {
    paying.value = false
    ElMessage.error(resolveApiError(error, '创建支付失败'))
  }
}

async function payWithAlipay() {
  const quitUrl = `${PAYMENT_ORIGIN}/subscribe`
  const returnUrl = `${PAYMENT_ORIGIN}/payment/result?method=ALIPAY`

  const res = await createAlipayPayment(selectedPlan.value.code, quitUrl, returnUrl)
  const { orderNo, formHtml } = res.data || {}
  if (!orderNo || !formHtml) throw new Error('未获取到支付宝支付参数')
  rememberPayment(orderNo, 'ALIPAY')
  pendingAlipayFormHtml.value = formHtml
  submitPendingAlipayForm()
}

function submitPendingAlipayForm() {
  if (!pendingAlipayFormHtml.value) throw new Error('支付宝支付参数已失效，请重新创建订单')
  paying.value = true
  showAlipayFallback.value = false
  submitAlipayPaymentForm(pendingAlipayFormHtml.value)
  if (alipayFallbackTimer) window.clearTimeout(alipayFallbackTimer)
  alipayFallbackTimer = window.setTimeout(() => {
    paying.value = false
    showAlipayFallback.value = true
    alipayFallbackTimer = null
  }, 5000)
}

async function payWithWechat() {
  const res = await createWxPayPayment(selectedPlan.value.code)
  const { orderNo, h5Url } = res.data || {}
  if (orderNo && h5Url) {
    rememberPayment(orderNo, 'WECHAT')
    const separator = h5Url.includes('?') ? '&' : '?'
    const redirectUrl = `${PAYMENT_ORIGIN}/payment/result?method=WECHAT&outTradeNo=${encodeURIComponent(orderNo)}`
    window.location.href = `${h5Url}${separator}redirect_url=${encodeURIComponent(redirectUrl)}`
  } else {
    throw new Error('未获取到支付链接')
  }
}

function rememberPayment(orderNo, method) {
  sessionStorage.setItem('yunxi_payment_order_no', orderNo)
  sessionStorage.setItem('yunxi_payment_method', method)
}

function goBack() {
  router.push({ name: 'subscribe' })
}

onMounted(loadPageData)
onUnmounted(() => {
  if (alipayFallbackTimer) window.clearTimeout(alipayFallbackTimer)
})
</script>


<template>
  <main class="app-page payment-page mobile-shell">
    <button class="payment-back" type="button" @click="goBack">‹</button>

    <section class="payment-card payment-methods-card">
        <h2>支付方式</h2>
        <button
          v-for="method in enabledMethods"
          :key="method.code"
          class="payment-method"
          :class="{ active: selectedMethod === method.code }"
          type="button"
          @click="selectedMethod = method.code"
        >
          <span class="payment-method-icon">
            <img v-if="method.iconUrl" :src="method.iconUrl" :alt="method.name" />
            <i v-else>{{ fallbackIcon(method) }}</i>
          </span>
          <span>{{ method.name }}</span>
          <b>{{ selectedMethod === method.code ? '已选择' : '选择' }}</b>
        </button>
        <p v-if="!enabledMethods.length" class="payment-empty">暂无可用支付方式，请联系管理员配置。</p>
    </section>

    <section v-if="purchaseNotice" class="payment-card payment-notice-card">
        <h2>购买须知</h2>
        <p class="payment-notice-title">请您仔细阅读以下说明内容，用户购买会员权益即视为您已阅读并同意说明内容</p>
        <ul class="payment-notice-list">
          <li v-for="(line, index) in purchaseNotice.split('\n').filter(l => l.trim())" :key="index">{{ line }}</li>
        </ul>
    </section>

    <section class="payment-paybar">
        <div>
          <span>{{ selectedPaymentMethod?.name || '请选择支付方式' }}</span>
          <strong v-if="selectedPlan">¥{{ formatAmount(selectedPlan.amount) }}{{ selectedPlan.billingPeriod === '年付' ? '/年' : '/月' }}</strong>
          <strong v-else>--</strong>
        </div>
        <el-button v-if="!showAlipayFallback" class="payment-confirm-button" :loading="paying" :disabled="!selectedPaymentMethod" @click="confirmPayment">
          确认支付
        </el-button>
        <el-button v-else class="payment-confirm-button" type="primary" @click="submitPendingAlipayForm">
          前往支付宝
        </el-button>
    </section>
  </main>
</template>
