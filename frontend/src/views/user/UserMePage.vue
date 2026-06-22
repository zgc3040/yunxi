<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import '../../css/user-me.css'
import StickerBrowser from './StickerBrowser.vue'
import { toggleStickerEnabled } from '../../api/auth'

const props = defineProps({
  authStore: { type: Object, required: true },
  isLoggedIn: { type: Boolean, required: true },
  quota: { type: Object, default: null },
  quotaPercent: { type: Number, required: true },
  userAvatarUrl: { type: String, required: true },
  userDisplayName: { type: String, required: true },
  userMembershipStatus: { type: String, required: true },
})

const emit = defineEmits(['login', 'shortcut', 'refresh-user'])

const showStickers = ref(false)
const stickerSwitch = ref(false)
const stickerLoading = ref(false)

watch(() => props.authStore.user?.stickerEnabled, (val) => {
  if (val !== undefined) stickerSwitch.value = val
}, { immediate: true })

async function handleStickerToggle(val) {
  stickerLoading.value = true
  try {
    const res = await toggleStickerEnabled(val)
    props.authStore.setUser(res.data)
    stickerSwitch.value = val
    ElMessage.success(val ? '已开启表情包回复' : '已关闭表情包回复')
  } catch {
    stickerSwitch.value = !val
    ElMessage.error('设置失败')
  } finally {
    stickerLoading.value = false
  }
}
</script>

<template>
  <section class="me-page">
    <StickerBrowser v-if="showStickers" @back="showStickers = false" />

    <template v-else>
      <section
        v-if="!isLoggedIn"
        class="me-login-card"
        role="button"
        tabindex="0"
        @click="$emit('login')"
        @keydown.enter.prevent="$emit('login')"
        @keydown.space.prevent="$emit('login')"
      >
        <div class="me-login-head">
          <div class="me-login-avatar">
            <svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
              <circle cx="24" cy="18" r="8" stroke="currentColor" stroke-width="2.5"/>
              <path d="M8 40c0-8.837 7.163-16 16-16s16 7.163 16 16" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>
            </svg>
          </div>
          <div>
            <h2>未登录</h2>
          </div>
        </div>
        <p>登录后可以创建角色、绑定微信、查看额度和领取邀请奖励。</p>
      </section>

      <template v-if="isLoggedIn">
        <section class="me-profile-card">
          <div class="me-user-head">
            <img class="me-avatar" :src="userAvatarUrl" alt="用户头像" />
            <div>
              <strong>{{ userDisplayName }}</strong>
              <p>{{ userMembershipStatus }}</p>
            </div>
          </div>
          <div class="me-quota-panel">
            <div class="me-quota-top">
              <div>
                <span>剩余额度</span>
                <strong>{{ quotaPercent }}%</strong>
              </div>
            </div>
            <el-progress :percentage="quotaPercent" :show-text="false" />
          </div>
        </section>
      </template>

      <section class="me-service-card">
        <button class="me-service-item" type="button" @click="$emit('shortcut', 'subscribe')">
          <span>充值 / 订阅</span>
          <strong>查看套餐、续费或升级额度。</strong>
        </button>
        <button class="me-service-item" type="button" @click="$emit('shortcut', 'usage')">
          <span>用量进度</span>
          <strong>查看额度消耗明细和对话记录。</strong>
        </button>
        <button class="me-service-item" type="button" @click="$emit('shortcut', 'invite')">
          <span>邀请好友</span>
          <strong>分享邀请码，双方都能获得奖励额度。</strong>
        </button>
        <div
          class="me-service-item me-service-item-with-switch"
          :class="{ 'me-service-disabled': !stickerSwitch }"
          @click="stickerSwitch ? (showStickers = true) : ElMessage.info('请先开启表情包回复')"
        >
          <div class="me-service-text">
            <span>表情包设置</span>
            <strong>{{ stickerSwitch ? '查看和管理 AI 回复中的表情包。' : '开启后可查看和管理表情包。' }}</strong>
          </div>
          <el-switch
            v-model="stickerSwitch"
            :loading="stickerLoading"
            @change="handleStickerToggle"
            @click.stop
          />
        </div>
        <button class="me-service-item" type="button" @click="$emit('shortcut', 'settings')">
          <span>设置</span>
          <strong>修改昵称、手机号和账号安全设置。</strong>
        </button>
      </section>
    </template>
  </section>
</template>

<style scoped>
.me-service-item-with-switch {
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: pointer;
}
.me-service-text {
  flex: 1;
  min-width: 0;
}
.me-service-disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
