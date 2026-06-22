import { computed, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import { createBindQrCode, fetchBindStatus } from '../api/bind'
import { resolveApiError } from '../api/http'

export function useWechatBind({ isLoggedIn, goLogin, onBound }) {
  const bindDialogVisible = ref(false)
  const bindInfo = ref(null)
  const bindStatus = ref(null)
  const bindQrImageUrl = ref('')
  const bindingRole = ref(null)
  const creatingBind = ref(false)
  const bindCountdown = ref(0)

  let bindPollTimer = null
  let bindCountdownTimer = null
  let bindPollingGeneration = null
  let bindGeneration = 0
  let bindExpiresAtMs = 0

  const bindStatusText = computed(() => {
    const status = bindStatus.value?.status
    if (status === 'BOUND') return '绑定成功'
    if (status === 'EXPIRED') return '二维码已过期'
    if (status === 'FAILED') return '绑定失败'
    if (status === 'CANCELLED') return '二维码已失效'
    return '等待扫码'
  })

  const isBindSuccess = computed(() => bindStatus.value?.status === 'BOUND')

  const isBindExpired = computed(() => {
    if (isBindSuccess.value) return false
    return bindStatus.value?.status === 'EXPIRED'
      || (bindStatus.value?.status === 'PENDING' && bindCountdown.value <= 0)
  })

  async function startBind(role) {
    if (!isLoggedIn.value) {
      goLogin()
      return
    }
    if (!role) return
    creatingBind.value = true
    const generation = ++bindGeneration
    clearBindTimers()
    bindPollingGeneration = null

    try {
      const response = await createBindQrCode(role.roleKey)
      if (generation !== bindGeneration) return
      const qrImageUrl = await renderQrCodeImage(response.data.qrCodeText || response.data.qrCodeUrl)
      if (generation !== bindGeneration) return
      bindingRole.value = role
      bindInfo.value = response.data
      bindQrImageUrl.value = qrImageUrl
      bindStatus.value = {
        status: 'PENDING',
        remainingSeconds: response.data.expiresInSeconds,
        message: '等待微信扫码确认',
      }
      bindExpiresAtMs = resolveExpiresAtMs(response.data)
      updateBindCountdown()
      bindDialogVisible.value = true
      startBindPolling(generation)
    } catch (error) {
      const msg = error?.response?.data?.message || error?.message || '创建绑定失败'
      if (generation !== bindGeneration) return
      if (msg.includes('超时') || msg.includes('timeout') || msg.includes('网络')) {
        ElMessage.warning('微信服务连接超时，请检查网络后重试')
      } else {
        ElMessage.error(msg)
      }
    } finally {
      if (generation === bindGeneration) creatingBind.value = false
    }
  }

  function startBindPolling(generation) {
    clearBindTimers()
    pollBindStatus(generation)
    bindPollTimer = window.setInterval(
      () => pollBindStatus(generation),
      Math.max(1, bindInfo.value?.pollIntervalSeconds || 2) * 1000,
    )
    bindCountdownTimer = window.setInterval(updateBindCountdown, 1000)
  }

  function clearBindTimers() {
    if (bindPollTimer) {
      window.clearInterval(bindPollTimer)
      bindPollTimer = null
    }
    if (bindCountdownTimer) {
      window.clearInterval(bindCountdownTimer)
      bindCountdownTimer = null
    }
  }

  function stopBindPolling() {
    bindGeneration += 1
    clearBindTimers()
    bindPollingGeneration = null
  }

  async function pollBindStatus(generation) {
    if (generation !== bindGeneration) return
    const sceneId = bindInfo.value?.sceneId
    if (!sceneId || bindPollingGeneration === generation) return
    bindPollingGeneration = generation
    try {
      const response = await fetchBindStatus(sceneId)
      if (generation !== bindGeneration || bindInfo.value?.sceneId !== sceneId) return
      if (response.data.status === 'PENDING' && bindCountdown.value <= 0) return
      bindStatus.value = response.data
      if (['BOUND', 'EXPIRED', 'CANCELLED', 'FAILED'].includes(response.data.status)) {
        stopBindPolling()
        if (response.data.status === 'BOUND') {
          if (onBound) await onBound()
        }
      }
    } catch (error) {
      if (generation !== bindGeneration) return
      bindStatus.value = {
        ...bindStatus.value,
        message: resolveApiError(error, '绑定状态查询失败，正在重试'),
      }
    } finally {
      if (bindPollingGeneration === generation) bindPollingGeneration = null
    }
  }

  function updateBindCountdown() {
    if (!bindStatus.value || bindStatus.value.status !== 'PENDING') return
    bindCountdown.value = Math.max(0, Math.ceil((bindExpiresAtMs - Date.now()) / 1000))
    if (bindCountdown.value === 0) {
      bindStatus.value = { ...bindStatus.value, status: 'EXPIRED', message: '二维码已过期', remainingSeconds: 0 }
      clearBindTimers()
    }
  }

  function resolveExpiresAtMs(info) {
    const expiresAtMs = Date.parse(info?.expiresAt || '')
    if (Number.isFinite(expiresAtMs)) return expiresAtMs
    return Date.now() + Math.max(0, Number(info?.expiresInSeconds) || 0) * 1000
  }

  async function refreshBindQrCode() {
    if (!bindingRole.value) return
    await startBind(bindingRole.value)
  }

  async function renderQrCodeImage(value) {
    if (!value) return ''
    if (value.startsWith('data:image/')) return value
    try {
      return await QRCode.toDataURL(value, {
        width: 280,
        margin: 2,
        color: { dark: '#20352f', light: '#fffaf2' },
      })
    } catch {
      return value
    }
  }

  onUnmounted(stopBindPolling)

  return {
    bindDialogVisible,
    bindInfo,
    bindStatus,
    bindQrImageUrl,
    bindingRole,
    creatingBind,
    bindCountdown,
    bindStatusText,
    isBindSuccess,
    isBindExpired,
    startBind,
    refreshBindQrCode,
    stopBindPolling,
  }
}
