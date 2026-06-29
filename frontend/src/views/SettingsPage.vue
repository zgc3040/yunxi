<script setup>
import '../css/settings.css'
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchCurrentUser, logout, sendChangePhoneSmsCode, toggleYouthMode, updateCurrentUserProfile, verifyChangePhone, toggleStickerEnabled } from '../api/auth'
import { resolveApiError } from '../api/http'
import { useAuthStore } from '../stores/auth'
import { resolveUserAvatarUrl } from '../utils/userAvatar'
import { isValidPhone } from '../utils/validation'
import { maskPhone } from '../utils/format'
import StickerBrowser from './user/StickerBrowser.vue'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const saving = ref(false)
const nicknameDialogVisible = ref(false)
const phoneDialogVisible = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
const teenMode = ref(false)
const teenDialogVisible = ref(false)
const logoutDialogVisible = ref(false)
const form = reactive({
  nickname: '',
})
const nicknameForm = reactive({
  nickname: '',
})
const phoneForm = reactive({
  phone: '',
  code: '',
})

const user = computed(() => authStore.user || {})
const isLoggedIn = computed(() => authStore.isAuthenticated)
let countdownTimer = null
let countdownDeadlineMs = 0
const registeredAt = computed(() => formatDateTime(user.value.createdAt))
const userAvatarUrl = computed(() => resolveUserAvatarUrl(user.value))

// Sticker
const showStickers = ref(false)
const stickerEnabled = ref(false)
const stickerDialogVisible = ref(false)

watch(() => authStore.user?.stickerEnabled, (val) => {
  if (val !== undefined) stickerEnabled.value = val
}, { immediate: true })

function openStickerDialog() {
  stickerDialogVisible.value = true
}

async function confirmStickerToggle() {
  const newValue = !stickerEnabled.value
  try {
    const res = await toggleStickerEnabled(newValue)
    authStore.setUser(res.data)
    stickerEnabled.value = newValue
    ElMessage.success(newValue ? '已开启表情包回复' : '已关闭表情包回复')
  } catch (error) {
    ElMessage.error('操作失败')
  }
  stickerDialogVisible.value = false
}

async function loadSettings() {
  if (!authStore.isAuthenticated) {
    return
  }
  loading.value = true
  try {
    const userResponse = await fetchCurrentUser()
    authStore.setSession(null, userResponse.data)
    form.nickname = userResponse.data.nickname || ''
    teenMode.value = userResponse.data.youthMode || false
  } catch (error) {
    ElMessage.error(resolveApiError(error, '设置同步失败'))
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  const nickname = form.nickname.trim()
  if (!nickname) {
    ElMessage.warning('请输入昵称')
    return false
  }
  saving.value = true
  try {
    const response = await updateCurrentUserProfile({ nickname })
    authStore.setSession(null, response.data)
    form.nickname = response.data.nickname || ''
    nicknameForm.nickname = response.data.nickname || ''
    ElMessage.success('资料已保存')
    return true
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
    return false
  } finally {
    saving.value = false
  }
}

function editNickname() {
  if (saving.value) {
    return
  }
  nicknameForm.nickname = user.value.nickname || user.value.displayName || ''
  nicknameDialogVisible.value = true
}

async function submitNickname() {
  if (saving.value) {
    return
  }
  form.nickname = nicknameForm.nickname
  const saved = await saveProfile()
  if (saved) {
    nicknameDialogVisible.value = false
  }
}

function openPhoneDialog() {
  phoneForm.phone = ''
  phoneForm.code = ''
  phoneDialogVisible.value = true
}

async function sendPhoneCode() {
  const phone = phoneForm.phone.trim()
  if (!isValidPhone(phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  sendingCode.value = true
  try {
    const response = await sendChangePhoneSmsCode(phone)
    ElMessage.success('验证码已发送')
    startPhoneCountdown(response.data?.retryAfter || 60)
  } catch (error) {
    ElMessage.error(resolveApiError(error, '验证码发送失败'))
  } finally {
    sendingCode.value = false
  }
}

function startPhoneCountdown(seconds) {
  countdownDeadlineMs = Date.now() + Math.max(0, Number(seconds) || 0) * 1000
  updatePhoneCountdown()
  if (countdownTimer) window.clearInterval(countdownTimer)
  countdownTimer = window.setInterval(updatePhoneCountdown, 1000)
}

function updatePhoneCountdown() {
  countdown.value = Math.max(0, Math.ceil((countdownDeadlineMs - Date.now()) / 1000))
  if (countdown.value === 0) stopPhoneCountdown()
}

function stopPhoneCountdown() {
  if (countdownTimer) {
    window.clearInterval(countdownTimer)
    countdownTimer = null
  }
  countdownDeadlineMs = 0
  countdown.value = 0
}

async function submitPhoneChange() {
  const phone = phoneForm.phone.trim()
  if (!isValidPhone(phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  const code = phoneForm.code.trim()
  if (code.length !== 6) {
    ElMessage.warning('请输入6位验证码')
    return
  }
  saving.value = true
  try {
    const response = await verifyChangePhone(phone, code)
    authStore.setSession(null, response.data)
    stopPhoneCountdown()
    ElMessage.success('手机号已修改')
    phoneDialogVisible.value = false
  } catch (error) {
    ElMessage.error(resolveApiError(error, '手机号修改失败'))
  } finally {
    saving.value = false
  }
}

function openLogoutDialog() {
  logoutDialogVisible.value = true
}

async function confirmLogout() {
  try {
    await logout()
  } catch {
    // ignore
  } finally {
    logoutDialogVisible.value = false
    authStore.clearSession()
    router.push({ name: 'me' })
  }
}

function openTeenDialog() {
  teenDialogVisible.value = true
}

async function confirmTeenMode() {
  const newValue = !teenMode.value
  try {
    const response = await toggleYouthMode(newValue)
    teenMode.value = response.data.youthMode
    authStore.setSession(null, response.data)
    ElMessage.success(newValue ? '已开启青少年模式' : '已关闭青少年模式')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
  teenDialogVisible.value = false
}

function formatDateTime(value) {
  if (!value) {
    return '暂无'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return '暂无'
  }
  const parts = [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0'),
  ]
  const timeParts = [
    String(date.getHours()).padStart(2, '0'),
    String(date.getMinutes()).padStart(2, '0'),
    String(date.getSeconds()).padStart(2, '0'),
  ]
  return `${parts.join('-')} ${timeParts.join(':')}`
}

onMounted(loadSettings)

onUnmounted(() => {
  stopPhoneCountdown()
})
</script>

<template>
  <main class="settings-page">
    <StickerBrowser v-if="showStickers" @back="showStickers = false" />

    <template v-else>
      <header class="settings-topbar">
      <button class="settings-back" type="button" aria-label="返回我的" @click="router.push({ name: 'me' })">‹</button>
      <h1>设置</h1>
    </header>

    <section v-if="!isLoggedIn" class="settings-card settings-empty-card">
      <h2>未登录</h2>
      <p>登录后可以管理昵称、查看绑定手机号。</p>
      <button class="settings-primary-button" type="button" @click="router.push({ name: 'login', query: { redirect: '/settings' } })">
        去登录
      </button>
    </section>

    <template v-else>
      <section class="settings-card settings-profile-card">
        <div class="settings-avatar">
          <img :src="userAvatarUrl" alt="用户头像" />
        </div>
        <div class="settings-list">
          <button type="button" @click="editNickname">
            <span>用户名</span>
            <strong>{{ user.displayName || user.nickname || '未设置' }}</strong>
            <i>›</i>
          </button>
          <button type="button" @click="openPhoneDialog">
            <span>手机号</span>
            <strong>{{ user.phone ? maskPhone(user.phone) : '未绑定' }}</strong>
            <i>›</i>
          </button>
          <div class="no-arrow">
            <span>注册时间</span>
            <strong>{{ registeredAt }}</strong>
          </div>
          <button type="button" @click="openTeenDialog">
            <span>青少年模式</span>
            <strong>{{ teenMode ? '已开启' : '未开启' }}</strong>
            <i>›</i>
          </button>
          <button type="button" @click="showStickers = true">
            <span>表情包回复</span>
            <strong class="sticker-status-action" @click.stop="openStickerDialog">{{ stickerEnabled ? '已开启' : '未开启' }}</strong>
            <i>›</i>
          </button>
          <button type="button" @click="router.push({ name: 'about' })">
            <span>关于 TheOnly</span>
            <strong></strong>
            <i>›</i>
          </button>
      </div>
      </section>
      <button class="settings-logout-card" type="button" @click="openLogoutDialog">
        退出登录
      </button>

      <el-dialog
        v-model="nicknameDialogVisible"
        class="settings-nickname-dialog"
        width="min(420px, calc(100vw - 32px))"
        :show-close="false"
        align-center
        append-to-body
      >
        <label class="settings-nickname-field">
          <span>用户名</span>
          <el-input
            v-model="nicknameForm.nickname"
            maxlength="100"
            size="large"
            placeholder="请输入用户名"
            @keyup.enter="submitNickname"
          />
        </label>
        <div class="settings-dialog-actions">
          <button type="button" class="settings-dialog-cancel" @click="nicknameDialogVisible = false">
            取消
          </button>
          <button type="button" class="settings-dialog-save" :disabled="saving" @click="submitNickname">
            {{ saving ? '保存中' : '保存' }}
          </button>
        </div>
      </el-dialog>

      <el-dialog
        v-model="stickerDialogVisible"
        class="settings-nickname-dialog"
        width="min(420px, calc(100vw - 32px))"
        :show-close="false"
        align-center
        append-to-body
      >
        <div class="settings-teen-dialog-body">
          <h3>表情包回复</h3>
          <p v-if="!stickerEnabled">开启后 AI 会在回复中插入表情包，让对话更生动有趣。</p>
          <p v-else>关闭后 AI 将不再使用表情包回复。</p>
        </div>
        <div class="settings-dialog-actions">
          <button type="button" class="settings-dialog-cancel" @click="stickerDialogVisible = false">
            取消
          </button>
          <button type="button" class="settings-dialog-save" @click="confirmStickerToggle">
            {{ stickerEnabled ? '确认关闭' : '确认开启' }}
          </button>
        </div>
      </el-dialog>

      <el-dialog
        v-model="phoneDialogVisible"
        class="phone-change-dialog"
        width="min(380px, calc(100vw - 32px))"
        :show-close="false"
        align-center
        append-to-body
      >
        <div class="phone-change-body">
          <h3>更换手机号</h3>
          <p class="phone-change-current">当前手机号：{{ user.phone ? maskPhone(user.phone) : '未绑定' }}</p>
        </div>
        <div class="phone-change-fields">
          <label class="phone-field-group">
            <span>新手机号</span>
            <el-input
              v-model="phoneForm.phone"
              maxlength="11"
              size="large"
              placeholder="请输入新手机号"
            />
          </label>
          <label class="phone-field-group">
            <span>验证码</span>
            <div class="phone-code-row">
              <el-input
                v-model="phoneForm.code"
                maxlength="6"
                size="large"
                placeholder="请输入验证码"
                @keyup.enter="submitPhoneChange"
              />
              <button
                type="button"
                class="phone-send-btn"
                :disabled="sendingCode || countdown > 0"
                @click="sendPhoneCode"
              >
                {{ sendingCode ? '发送中' : countdown > 0 ? `${countdown}s` : '获取验证码' }}
              </button>
            </div>
          </label>
        </div>
        <div class="phone-change-actions">
          <button type="button" class="phone-btn-cancel" @click="phoneDialogVisible = false">取消</button>
          <button type="button" class="phone-btn-save" :disabled="saving" @click="submitPhoneChange">
            {{ saving ? '保存中' : '确认修改' }}
          </button>
        </div>
      </el-dialog>

      <el-dialog
        v-model="teenDialogVisible"
        class="settings-nickname-dialog"
        width="min(420px, calc(100vw - 32px))"
        :show-close="false"
        align-center
        append-to-body
      >
        <div class="settings-teen-dialog-body">
          <h3>青少年模式</h3>
          <p v-if="!teenMode">开启后将限制部分内容展示，保护未成年人健康使用。</p>
          <p v-else>青少年模式当前已开启，关闭后将恢复正常内容展示。</p>
        </div>
        <div class="settings-dialog-actions">
          <button type="button" class="settings-dialog-cancel" @click="teenDialogVisible = false">
            取消
          </button>
          <button type="button" class="settings-dialog-save" @click="confirmTeenMode">
            {{ teenMode ? '确认关闭' : '确认开启' }}
          </button>
        </div>
      </el-dialog>

      <el-dialog
        v-model="logoutDialogVisible"
        class="logout-confirm-dialog"
        width="min(320px, calc(100vw - 32px))"
        :show-close="false"
        align-center
        append-to-body
      >
        <div class="logout-confirm-body">
          <div class="logout-icon-ring">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path d="M9 3H5a2 2 0 00-2 2v14a2 2 0 002 2h4" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
              <polyline points="16,17 21,12 16,7" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <line x1="21" y1="12" x2="9" y2="12" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
            </svg>
          </div>
          <h3>确认退出</h3>
        </div>
        <div class="logout-confirm-actions">
          <button class="logout-btn-cancel" type="button" @click="logoutDialogVisible = false">再想想</button>
          <button class="logout-btn-confirm" type="button" @click="confirmLogout">确认退出</button>
        </div>
      </el-dialog>
    </template>
    </template>
  </main>
</template>
