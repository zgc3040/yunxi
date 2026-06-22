<script setup>
import '../css/invite.css'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { bindInviteCode, fetchInvitationRecords, fetchInvitationSummary } from '../api/invitation'
import { fetchCurrentQuota } from '../api/auth'
import { resolveApiError } from '../api/http'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const loading = ref(false)
const binding = ref(false)
const summary = ref(null)
const records = ref([])
const quota = ref(null)
const inviteCodeInput = ref('')
const copied = ref(false)
const successDialogVisible = ref(false)
const successRewardInfo = ref('')

const quotaPercent = computed(() => quota.value?.remainingPercent ?? 0)
const fallbackInviteCode = computed(() => {
  const userId = authStore.user?.id
  if (!userId) {
    return ''
  }
  return createInviteCode(Number(userId))
})
const displayInviteCode = computed(() => summary.value?.inviteCode || fallbackInviteCode.value)

function formatTokenQuota(value) {
  if (!value) {
    return '0 token'
  }
  if (value >= 10000) {
    return `${Math.round(value / 10000)} 万 token`
  }
  return `${value} token`
}

function createInviteCode(userId) {
  const codeSpace = 26 ** 5
  const multiplier = 7919
  const offset = 104729
  let encoded = ((userId * multiplier + offset) % codeSpace + codeSpace) % codeSpace
  const chars = Array.from({ length: 5 }, () => 'A')
  for (let index = chars.length - 1; index >= 0; index -= 1) {
    chars[index] = String.fromCharCode(65 + (encoded % 26))
    encoded = Math.floor(encoded / 26)
  }
  return chars.join('')
}

async function loadPageData() {
  loading.value = true
  try {
    const [summaryResponse, recordsResponse, quotaResponse] = await Promise.all([
      fetchInvitationSummary(),
      fetchInvitationRecords(),
      fetchCurrentQuota(),
    ])
    summary.value = summaryResponse.data
    records.value = recordsResponse.data
    quota.value = quotaResponse.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '邀请信息加载失败'))
  } finally {
    loading.value = false
  }
}

async function copyInviteCode() {
  if (!displayInviteCode.value) {
    return
  }
  try {
    await navigator.clipboard.writeText(displayInviteCode.value)
    ElMessage.success('邀请码已复制')
  } catch {
    ElMessage.info(`邀请码：${displayInviteCode.value}`)
  }
}

async function handleBindInviteCode() {
  if (!inviteCodeInput.value.trim()) {
    ElMessage.warning('请输入邀请码')
    return
  }
  binding.value = true
  try {
    const response = await bindInviteCode(inviteCodeInput.value)
    summary.value = response.data
    inviteCodeInput.value = ''
    successRewardInfo.value = response.data?.lastBindReward || ''
    successDialogVisible.value = true
    await loadPageData()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '邀请码绑定失败'))
  } finally {
    binding.value = false
  }
}

function goBack() {
  router.push({ name: 'me' })
}

onMounted(loadPageData)

onMounted(() => {
  if (typeof route.query.inviteCode === 'string') {
    inviteCodeInput.value = route.query.inviteCode
  }
})
</script>

<template>
  <main class="app-page invite-page mobile-shell">
    <button class="invite-back" type="button" @click="goBack">‹</button>

    <section class="invite-hero">
      <h1>邀请奖励</h1>
      <p>把邀请码发给朋友，对方绑定后可获得会员时长奖励。</p>

      <div class="invite-code-card">
        <span>我的邀请码</span>
        <strong>{{ displayInviteCode || '-' }}</strong>
        <button type="button" @click="copyInviteCode">复制邀请码</button>
      </div>
    </section>

    <section class="invite-stats">
      <article>
        <span>已邀请</span>
        <strong>{{ summary?.invitedCount || 0 }}</strong>
      </article>
      <article v-if="summary?.membershipRewardEnabled && summary?.membershipRewardThreshold > 0">
        <span>距下次奖励</span>
        <strong>{{ summary.membershipRewardThreshold - (summary?.invitedCount || 0) % summary.membershipRewardThreshold }} 人</strong>
      </article>
    </section>

    <section class="invite-bind-card">
      <div>
        <h2>填写邀请码</h2>
        <p v-if="summary?.bound">已绑定邀请人：{{ summary.boundInviterName }}</p>
        <p v-else>{{ summary?.inviteBindHint || '填写邀请码仅在注册三天内有效' }}</p>
      </div>
      <div v-if="!summary?.bound && !summary?.inviteExpired" class="invite-input-row">
        <el-input v-model="inviteCodeInput" size="large" maxlength="24" placeholder="请输入邀请码" />
        <el-button class="invite-bind-button" type="primary" :loading="binding" @click="handleBindInviteCode">
          绑定
        </el-button>
      </div>
    </section>

    <section class="invite-rule-card">
      <h2>奖励规则</h2>
      <div v-if="summary?.membershipRewardEnabled && summary?.membershipRewardThreshold > 0">
        <span>会员时长奖励</span>
        <strong>每邀请{{ summary.membershipRewardThreshold }}人赠{{ summary.membershipRewardDays % 30 === 0 ? (summary.membershipRewardDays / 30) + '个月' : summary.membershipRewardDays + '天' }}会员</strong>
      </div>
      <p>每个账号只能绑定一次邀请码，不能填写自己的邀请码。</p>
    </section>

    <section v-if="records.length" class="invite-records">
      <h2>邀请记录</h2>
      <article v-for="record in records" :key="record.id">
        <div>
          <strong>{{ record.inviteeNickname }}</strong>
          <span>{{ record.inviteePhoneMask }}</span>
        </div>
        <p>+{{ formatTokenQuota(record.rewardQuota) }}</p>
      </article>
    </section>

    <!-- 绑定成功弹窗 -->
    <el-dialog v-model="successDialogVisible" width="340px" :close-on-click-modal="false" :show-close="false" center>
      <div class="bind-success-dialog">
        <div class="bind-success-icon">
          <svg viewBox="0 0 52 52" fill="none" width="64" height="64">
            <circle cx="26" cy="26" r="24" stroke="#0f8f77" stroke-width="2.5" fill="none" />
            <path d="M15 27l7 7 15-15" stroke="#0f8f77" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" fill="none" />
          </svg>
        </div>
        <h3>绑定成功</h3>
        <p v-if="successRewardInfo" class="bind-reward-text">{{ successRewardInfo }}</p>
        <p v-else class="bind-reward-text">奖励已发放到您的账户</p>
        <el-button type="primary" class="bind-success-btn" @click="successDialogVisible = false">知道了</el-button>
      </div>
    </el-dialog>
  </main>
</template>
