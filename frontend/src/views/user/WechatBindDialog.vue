<script setup>
import '../../css/wechat-bind.css'

const props = defineProps({
  visible: Boolean,
  bindInfo: Object,
  bindQrImageUrl: String,
  bindingRole: Object,
  creatingBind: Boolean,
  bindCountdown: Number,
  bindStatusText: String,
  isBindSuccess: Boolean,
  isBindExpired: Boolean,
})

const emit = defineEmits(['update:visible', 'refresh', 'close'])
</script>

<template>
  <el-dialog
    :model-value="visible"
    class="wechat-bind-dialog"
    width="min(520px, 92vw)"
    :show-close="false"
    align-center
    @update:model-value="emit('update:visible', $event)"
    @closed="emit('close')"
  >
    <template #header>
      <div class="wechat-bind-header">
        <div>
          <p class="eyebrow">WeChat Claw</p>
          <h2>微信角色绑定</h2>
          <span>扫码后，这个角色会作为微信联系人和你聊天。</span>
        </div>
        <button class="dialog-close-icon" type="button" @click="emit('update:visible', false)">×</button>
      </div>
    </template>
    <div v-if="bindInfo" class="bind-dialog">
      <div class="bind-role">
        <span>当前角色</span>
        <strong>{{ bindingRole?.name }}</strong>
      </div>
      <div v-if="isBindExpired" class="bind-expired">
        <span class="expired-icon">!</span>
        <strong>二维码已过期</strong>
        <p>请刷新二维码后重新扫码。</p>
        <button class="bind-primary-action" type="button" :disabled="creatingBind" @click="emit('refresh')">
          刷新二维码
        </button>
      </div>
      <div v-else-if="isBindSuccess" class="bind-success">
        <div class="bind-success-icon">
          <svg viewBox="0 0 52 52" xmlns="http://www.w3.org/2000/svg">
            <circle class="bs-circle" cx="26" cy="26" r="24" />
            <polyline class="bs-check" points="15,27 23,35 38,18" />
          </svg>
        </div>
        <strong>绑定成功</strong>
        <p>{{ bindingRole?.name }} 已接入微信，现在可以直接在微信里聊天。</p>
        <div class="bind-particles" aria-hidden="true">
          <span v-for="i in 12" :key="i" class="bp-dot" :style="{ animationDelay: `${0.2 + i * 0.08}s`, left: `${10 + (i % 6) * 16}%` }"></span>
        </div>
        <button class="bind-primary-action" type="button" @click="emit('update:visible', false)">
          完成
        </button>
      </div>
      <template v-else>
        <div class="qr-shell">
          <img class="qr-code" :src="bindQrImageUrl || bindInfo.qrCodeText || bindInfo.qrCodeUrl" alt="微信 iLink 登录二维码" />
        </div>
        <div class="bind-state-row">
          <span>{{ bindStatusText }}</span>
          <span>剩余 {{ bindCountdown }} 秒</span>
        </div>
        <p class="bind-hint">
          请使用要接入平台的微信扫码并在手机上确认授权，激活成功后会自动提示。
        </p>
      </template>
    </div>
    <template v-if="!isBindSuccess" #footer>
      <button class="bind-secondary-action" type="button" @click="emit('update:visible', false)">关闭</button>
    </template>
  </el-dialog>
</template>
