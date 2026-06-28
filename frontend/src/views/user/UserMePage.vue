<script setup>
import { computed, ref } from 'vue'
import '../../css/user-me.css'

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
</script>

<template>
  <section class="me-page">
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
      <button class="me-service-item" type="button" @click="$emit('shortcut', 'settings')">
        <span>设置</span>
        <strong>修改昵称、手机号、表情包和账号安全设置。</strong>
      </button>
    </section>
  </section>
</template>

<style scoped>
</style>
