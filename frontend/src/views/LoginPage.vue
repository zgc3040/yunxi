<script setup>
import '../css/login.css'
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { fetchCaptcha, fetchCurrentQuota, loginWithSmsCode, sendSmsCode } from '../api/auth'
import { resolveApiError } from '../api/http'
import { isValidPhone } from '../utils/validation'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const phone = ref('')
const code = ref('')
const inviteCode = ref(typeof route.query.inviteCode === 'string' ? route.query.inviteCode : '')
const loadingCode = ref(false)
const loggingIn = ref(false)
const countdown = ref(0)
const debugCode = ref('')
const isDev = import.meta.env.DEV
const agreed = ref(false)

// Slider captcha state
const isMobile = ref(false)
const captchaRequired = ref(false)
const captchaId = ref('')
const captchaBg = ref('')
const captchaPiece = ref('')
const captchaPieceY = ref(0)
const captchaVerified = ref(false)

// Slider drag state
const sliderTrack = ref(null)
const sliderX = ref(0)
const sliderDragging = ref(false)
const sliderStartX = ref(0)
const sliderMaxX = ref(0)

const canSendCode = computed(() => {
  if (!isValidPhone(phone.value) || countdown.value > 0) return false
  if (captchaRequired.value && !captchaVerified.value) return false
  return true
})

let countdownTimer = null
let countdownDeadlineMs = 0

function detectMobile() {
  const ua = navigator.userAgent || ''
  isMobile.value = /mobile|android|iphone|ipad|ipod|webos|blackberry|windows phone/i.test(ua)
  captchaRequired.value = !isMobile.value
}

async function loadCaptcha() {
  if (!captchaRequired.value) return
  try {
    const response = await fetchCaptcha()
    const data = response.data
    captchaId.value = data.captchaId
    captchaBg.value = data.bgImage
    captchaPiece.value = data.pieceImage
    captchaPieceY.value = data.y
    captchaVerified.value = false
    sliderX.value = 0
  } catch {
    // ignore
  }
}

// Slider drag handlers
function onSliderStart(e) {
  if (captchaVerified.value) return
  sliderDragging.value = true
  const clientX = e.touches ? e.touches[0].clientX : e.clientX
  sliderStartX.value = clientX
  sliderMaxX.value = sliderTrack.value ? sliderTrack.value.offsetWidth - 42 : 278
  e.preventDefault()
}

function onSliderMove(e) {
  if (!sliderDragging.value) return
  const clientX = e.touches ? e.touches[0].clientX : e.clientX
  let x = clientX - sliderStartX.value
  x = Math.max(0, Math.min(x, sliderMaxX.value))
  sliderX.value = x
}

async function onSliderEnd() {
  if (!sliderDragging.value) return
  sliderDragging.value = false
  // Send the x position to verify (scale from display to image coordinate)
  const displayWidth = sliderMaxX.value || 278
  const imageWidth = 320 - 42 - 20 // BG_WIDTH - PIECE_W - margin
  const xRatio = imageWidth / displayWidth
  const captchaX = Math.round(sliderX.value * xRatio + 42) // offset for piece start
  loadingCode.value = true
  try {
    const response = await sendSmsCode(phone.value, captchaId.value, captchaX)
    captchaVerified.value = true
    debugCode.value = response.data.debugCode || ''
    startCountdown(response.data.retryAfter || 60)
    ElMessage.success('验证码已发送')
  } catch (error) {
    sliderX.value = 0
    if (error?.response?.data?.code === 40016 || error?.response?.data?.code === 40017) {
      loadCaptcha()
    }
    ElMessage.error(resolveErrorMessage(error, '验证失败'))
  } finally {
    loadingCode.value = false
  }
}

async function handleSendCode() {
  if (!isValidPhone(phone.value)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  loadingCode.value = true
  try {
    const response = await sendSmsCode(phone.value, captchaId.value, 0)
    debugCode.value = response.data.debugCode || ''
    startCountdown(response.data.retryAfter || 60)
    ElMessage.success('验证码已发送')
  } catch (error) {
    if (error?.response?.data?.code === 40016 || error?.response?.data?.code === 40017) {
      loadCaptcha()
    }
    ElMessage.error(resolveErrorMessage(error, '验证码发送失败'))
  } finally {
    loadingCode.value = false
  }
}

async function handleLogin() {
  if (!agreed.value) {
    ElMessage.warning('请先阅读并同意使用协议')
    return
  }
  if (!isValidPhone(phone.value) || !/^\d{6}$/.test(code.value)) {
    ElMessage.warning('请输入手机号和 6 位验证码')
    return
  }
  loggingIn.value = true
  try {
    const response = await loginWithSmsCode(phone.value, code.value, inviteCode.value.trim())
    authStore.setSession(null, response.data.user)
    await fetchCurrentQuota()
    ElMessage.success(response.data.newUser ? '注册并登录成功' : '登录成功')
    router.replace(resolveSafeRedirect(route.query.redirect))
  } catch (error) {
    ElMessage.error(resolveErrorMessage(error, '登录失败'))
  } finally {
    loggingIn.value = false
  }
}

function startCountdown(seconds) {
  countdownDeadlineMs = Date.now() + Math.max(0, Number(seconds) || 0) * 1000
  updateCountdown()
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
  countdownTimer = window.setInterval(updateCountdown, 1000)
}

function updateCountdown() {
  countdown.value = Math.max(0, Math.ceil((countdownDeadlineMs - Date.now()) / 1000))
  if (countdown.value === 0 && countdownTimer) {
    window.clearInterval(countdownTimer)
    countdownTimer = null
  }
}

const resolveErrorMessage = resolveApiError

function resolveSafeRedirect(value) {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//') ? value : '/'
}

onMounted(() => {
  detectMobile()
  loadCaptcha()
  document.addEventListener('mousemove', onSliderMove)
  document.addEventListener('mouseup', onSliderEnd)
  document.addEventListener('touchmove', onSliderMove, { passive: false })
  document.addEventListener('touchend', onSliderEnd)
})

onUnmounted(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
  }
  document.removeEventListener('mousemove', onSliderMove)
  document.removeEventListener('mouseup', onSliderEnd)
  document.removeEventListener('touchmove', onSliderMove)
  document.removeEventListener('touchend', onSliderEnd)
})
</script>

<template>
  <main class="login-page">
    <button class="login-back-button" aria-label="返回首页" @click="router.push('/')">
      <el-icon><ArrowLeft /></el-icon>
    </button>

    <section class="auth-card">
      <h1>TheOnly</h1>

      <label class="auth-field" aria-label="手机号">
        <el-input v-model="phone" size="large" maxlength="11" placeholder="请输入手机号" />
      </label>

      <label class="auth-field" aria-label="短信验证码">
        <!-- Slider captcha (desktop only) -->
        <div v-if="captchaRequired && captchaBg" class="slider-captcha">
          <div class="slider-captcha-bg" :style="{ backgroundImage: `url(${captchaBg})` }">
            <img
              v-if="captchaPiece"
              :src="captchaPiece"
              class="slider-captcha-piece"
              :style="{ left: sliderX + 'px', top: captchaPieceY + 'px' }"
              alt=""
            />
          </div>
          <div
            ref="sliderTrack"
            class="slider-track"
            :class="{ 'slider-verified': captchaVerified, 'slider-dragging': sliderDragging }"
          >
            <div class="slider-fill" :style="{ width: (sliderX + 21) + 'px' }"></div>
            <div
              class="slider-thumb"
              :style="{ transform: `translateX(${sliderX}px)` }"
              @mousedown="onSliderStart"
              @touchstart="onSliderStart"
            >
              <svg v-if="!captchaVerified" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" width="18" height="18">
                <polyline points="9 18 15 12 9 6"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" width="18" height="18">
                <polyline points="6 12 10 16 18 8"/>
              </svg>
            </div>
            <span class="slider-text">{{ captchaVerified ? '验证成功' : '请拖动滑块完成验证' }}</span>
          </div>
          <button v-if="!captchaVerified" class="slider-refresh" @click="loadCaptcha" title="换一张">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16">
              <path d="M1 4v6h6"/><path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"/>
            </svg>
          </button>
        </div>
        <div class="auth-code-row">
          <el-input v-model="code" size="large" maxlength="6" placeholder="请输入短信验证码" />
          <el-button
            class="code-button"
            size="large"
            :disabled="!canSendCode"
            :loading="loadingCode"
            @click="handleSendCode"
          >
            {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
          </el-button>
        </div>
      </label>

      <label class="auth-field" aria-label="邀请码">
        <el-input v-model="inviteCode" size="large" maxlength="24" placeholder="请输入邀请码（可不填）" />
      </label>

      <div class="login-helper-row">
        <span>新用户首次登录即自动注册</span>
      </div>

      <p v-if="debugCode && isDev" class="debug-code">验证码：{{ debugCode }}</p>

      <el-button
        class="login-submit"
        type="primary"
        size="large"
        :loading="loggingIn"
        @click="handleLogin"
      >
        登录
      </el-button>

      <el-checkbox v-model="agreed" class="agreement">
        我已阅读并同意
        <RouterLink class="agreement-link" :to="{ name: 'privacy' }">《隐私政策》</RouterLink>
        和
        <RouterLink class="agreement-link" :to="{ name: 'terms' }">《服务协议》</RouterLink>
      </el-checkbox>
    </section>
  </main>
</template>
