<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { queryAlipayOrderStatus, queryWxPayOrderStatus } from '../api/subscription'
import { resolveApiError } from '../api/http'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const success = ref(false)
const failed = ref(false)
const message = ref('')
const dots = ref('')
let dotTimer = null
let delayTimer = null
let resolveDelay = null
let cancelled = false

onMounted(async () => {
  cancelled = false
  const outTradeNo = String(route.query.out_trade_no || route.query.outTradeNo || sessionStorage.getItem('yunxi_payment_order_no') || '')
  const method = String(route.query.method || sessionStorage.getItem('yunxi_payment_method') || 'ALIPAY').toUpperCase()

  // Loading dots animation
  dotTimer = setInterval(() => {
    dots.value = dots.value.length >= 3 ? '' : dots.value + '.'
  }, 400)

  if (!outTradeNo) {
    message.value = '未找到订单信息'
    failed.value = true
    loading.value = false
    return
  }

  try {
    const queryOrder = method === 'WECHAT' ? queryWxPayOrderStatus : queryAlipayOrderStatus
    for (let attempt = 0; attempt < 8; attempt += 1) {
      const res = await queryOrder(outTradeNo)
      if (cancelled) return
      if (res.data?.payStatus === 'PAID') {
        success.value = true
        message.value = '支付成功，额度已到账'
        sessionStorage.removeItem('yunxi_payment_order_no')
        sessionStorage.removeItem('yunxi_payment_method')
        break
      }
      if (attempt < 7) await waitForNextPoll(2000)
    }
    if (!cancelled && !success.value) {
      message.value = '支付处理中，请稍后查看订单状态'
    }
  } catch (error) {
    if (!cancelled) {
    message.value = resolveApiError(error, '查询支付结果失败')
    failed.value = true
    }
  } finally {
    if (!cancelled) loading.value = false
    if (dotTimer) clearInterval(dotTimer)
  }
})

onUnmounted(() => {
  cancelled = true
  cancelPollDelay()
  if (dotTimer) clearInterval(dotTimer)
})

function waitForNextPoll(ms) {
  if (cancelled) return Promise.resolve()
  return new Promise((resolve) => {
    resolveDelay = resolve
    delayTimer = window.setTimeout(() => {
      delayTimer = null
      resolveDelay = null
      resolve()
    }, ms)
  })
}

function cancelPollDelay() {
  if (delayTimer) window.clearTimeout(delayTimer)
  delayTimer = null
  if (resolveDelay) resolveDelay()
  resolveDelay = null
}

function goHome() {
  router.replace({ name: 'me' })
}

function goSubscribe() {
  router.replace({ name: 'subscribe' })
}
</script>

<template>
  <main class="payment-result-page">
    <div class="result-card">
      <!-- Loading state -->
      <div v-if="loading" class="result-loading">
        <div class="result-spinner"></div>
        <h2>正在确认支付结果{{ dots }}</h2>
        <p>请稍候，正在向支付平台核实</p>
      </div>

      <!-- Result state -->
      <template v-else>
        <!-- Success icon -->
        <div v-if="success" class="result-icon-wrap success">
          <svg class="result-icon" viewBox="0 0 52 52" fill="none">
            <circle cx="26" cy="26" r="24" stroke="currentColor" stroke-width="2.5" fill="none" />
            <path class="result-check" d="M15 27l7 7 15-15" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" fill="none" />
          </svg>
        </div>

        <!-- Failed / Pending icon -->
        <div v-else class="result-icon-wrap pending">
          <svg class="result-icon" viewBox="0 0 52 52" fill="none">
            <circle cx="26" cy="26" r="24" stroke="currentColor" stroke-width="2.5" fill="none" />
            <line x1="26" y1="18" x2="26" y2="30" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
            <circle cx="26" cy="36" r="2" fill="currentColor" />
          </svg>
        </div>

        <h2 class="result-title">{{ success ? '支付成功' : '支付结果' }}</h2>
        <p class="result-message">{{ message }}</p>

        <div class="result-actions">
          <button v-if="success" class="result-btn primary" @click="goHome">进入首页</button>
          <template v-else>
            <button class="result-btn primary" @click="goSubscribe">返回订阅</button>
            <button class="result-btn ghost" @click="goHome">返回首页</button>
          </template>
          <button v-if="!success && !failed" class="result-btn ghost" @click="goSubscribe">返回订阅页</button>
        </div>
      </template>
    </div>
  </main>
</template>

<style scoped>
.payment-result-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    radial-gradient(circle at 30% 20%, rgba(207, 231, 220, 0.3), transparent 40%),
    radial-gradient(circle at 70% 80%, rgba(200, 220, 255, 0.2), transparent 40%),
    #faf7f2;
}

.result-card {
  width: 100%;
  max-width: 380px;
  border-radius: 28px;
  padding: 48px 32px 40px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 24px 64px rgba(80, 62, 44, 0.1);
  backdrop-filter: blur(20px);
  text-align: center;
  animation: cardIn 0.35s ease-out;
}

@keyframes cardIn {
  from { opacity: 0; transform: translateY(24px) scale(0.96); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

/* Loading */
.result-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.result-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid rgba(37, 120, 255, 0.15);
  border-top-color: #2578ff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.result-loading h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #29251f;
}

.result-loading p {
  margin: 0;
  font-size: 13px;
  color: #999;
}

/* Icon */
.result-icon-wrap {
  margin: 0 auto 20px;
  width: 72px;
  height: 72px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.result-icon-wrap.success {
  color: #0f8f77;
  animation: popIn 0.4s ease-out 0.1s both;
}

.result-icon-wrap.pending {
  color: #f5a623;
  animation: popIn 0.4s ease-out 0.1s both;
}

@keyframes popIn {
  from { opacity: 0; transform: scale(0.5); }
  50% { transform: scale(1.1); }
  to { opacity: 1; transform: scale(1); }
}

.result-icon {
  width: 72px;
  height: 72px;
}

.result-check {
  stroke-dasharray: 40;
  stroke-dashoffset: 40;
  animation: drawCheck 0.5s ease-out 0.4s forwards;
}

@keyframes drawCheck {
  to { stroke-dashoffset: 0; }
}

/* Text */
.result-title {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 800;
  color: #29251f;
}

.result-message {
  margin: 0 0 16px;
  font-size: 14px;
  color: #7b7165;
  line-height: 1.6;
}

.result-detail {
  display: inline-block;
  padding: 8px 18px;
  border-radius: 999px;
  background: rgba(15, 143, 119, 0.08);
  color: #0f8f77;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 28px;
}

/* Actions */
.result-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 8px;
}

.result-btn {
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 999px;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease, background 0.15s ease;
}

.result-btn.primary {
  background: #2578ff;
  color: #fff;
  box-shadow: 0 8px 24px rgba(37, 120, 255, 0.28);
}

.result-btn.primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 12px 28px rgba(37, 120, 255, 0.36);
  background: #1a6aee;
}

.result-btn.ghost {
  background: transparent;
  color: #8a7c6e;
  border: 1px solid rgba(119, 101, 80, 0.15);
}

.result-btn.ghost:hover {
  background: rgba(0, 0, 0, 0.03);
}
</style>
