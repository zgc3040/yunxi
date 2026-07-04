<template>
  <main class="auth-page register-page">
    <header class="register-header">
      <button type="button" aria-label="返回登录" @click="router.push('/login')">
        <span></span>
      </button>
      <h1>注册</h1>
    </header>

    <form class="auth-form register-form" @submit.prevent="handleSubmit">
      <label class="auth-field">
        <input v-model.trim="form.account" autocomplete="username" placeholder="请输入手机号或邮箱" type="text" />
      </label>

      <label class="auth-field auth-field-with-action">
        <input v-model.trim="form.verifyCode" autocomplete="one-time-code" maxlength="6" :placeholder="verifyCodePlaceholder" type="text" />
        <button class="field-text-button" type="button" :disabled="codeSending || countdown > 0" @click="sendRegisterCode">
          {{ countdown > 0 ? `${countdown}s` : codeSending ? '发送中' : '获取验证码' }}
        </button>
      </label>

      <label class="auth-field auth-field-with-action">
        <input
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          autocomplete="new-password"
          placeholder="请输入密码，8-16位"
        />
        <button class="eye-button" type="button" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword">
          <span></span>
        </button>
      </label>

      <label class="auth-field auth-field-with-action">
        <input
          v-model="form.confirmPassword"
          :type="showConfirmPassword ? 'text' : 'password'"
          autocomplete="new-password"
          placeholder="请再次输入密码"
        />
        <button
          class="eye-button"
          type="button"
          :aria-label="showConfirmPassword ? '隐藏密码' : '显示密码'"
          @click="showConfirmPassword = !showConfirmPassword"
        >
          <span></span>
        </button>
      </label>

      <p v-if="errorMessage" class="auth-error">{{ errorMessage }}</p>

      <button class="auth-submit" type="submit" :disabled="submitting">
        {{ submitting ? '注册中...' : '注册' }}
      </button>

      <label class="agreement-row">
        <input v-model="agreed" type="checkbox" />
        <span>
          我已阅读并同意
          <RouterLink to="/privacy">《隐私政策》</RouterLink>
          和
          <RouterLink to="/terms">《服务协议》</RouterLink>
        </span>
      </label>

      <p class="switch-auth">
        已有账号？
        <button type="button" @click="router.push('/login')">去登陆</button>
      </p>
    </form>
  </main>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref } from 'vue';
import { RouterLink, useRoute, useRouter } from 'vue-router';
import { emailRegister, mobileRegister, sendEmailRegisterCode, sendSmsRegisterCode } from '@/api/auth';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();
const agreed = ref(false);
const showPassword = ref(false);
const showConfirmPassword = ref(false);
const submitting = ref(false);
const codeSending = ref(false);
const countdown = ref(0);
const errorMessage = ref('');
let countdownTimer: number | undefined;
const form = reactive({
  account: '',
  verifyCode: '',
  password: '',
  confirmPassword: ''
});

const registerMode = computed<'mobile' | 'email' | ''>(() => {
  const account = form.account.trim();
  if (isMobileAccount(account)) {
    return 'mobile';
  }
  if (isEmailAccount(account)) {
    return 'email';
  }
  return '';
});
const verifyCodePlaceholder = computed(() => registerMode.value === 'email' ? '请输入邮箱验证码' : '请输入短信验证码');
const inviteCode = computed(() => {
  const value = route.query.invite;
  return typeof value === 'string' ? value.trim() : '';
});

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer);
  }
});

async function handleSubmit() {
  const mode = validateAccount();
  if (!mode) {
    return;
  }
  if (!form.verifyCode) {
    errorMessage.value = mode === 'email' ? '请输入邮箱验证码' : '请输入短信验证码';
    return;
  }
  if (!form.password) {
    errorMessage.value = '请输入密码';
    return;
  }
  if (!form.confirmPassword) {
    errorMessage.value = '请再次输入密码';
    return;
  }
  if (!agreed.value) {
    errorMessage.value = '请先阅读并同意隐私政策和服务协议';
    return;
  }
  if (form.password !== form.confirmPassword) {
    errorMessage.value = '两次输入的密码不一致';
    return;
  }

  submitting.value = true;
  errorMessage.value = '';
  try {
    const result = mode === 'email'
      ? await emailRegister({
        email: form.account,
        emailCode: form.verifyCode,
        password: form.password,
        confirmPassword: form.confirmPassword,
        inviteCode: inviteCode.value || undefined
      })
      : await mobileRegister({
        mobile: form.account,
        smsCode: form.verifyCode,
        password: form.password,
        confirmPassword: form.confirmPassword,
        inviteCode: inviteCode.value || undefined
      });
    authStore.setSession(result.data.token, result.data.user);
    router.replace('/home');
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '注册失败，请检查账号、密码和验证码');
  } finally {
    submitting.value = false;
  }
}

async function sendRegisterCode() {
  const mode = validateAccount();
  if (!mode) {
    return;
  }

  codeSending.value = true;
  errorMessage.value = '';
  try {
    if (mode === 'email') {
      await sendEmailRegisterCode({
        email: form.account
      });
    } else {
      await sendSmsRegisterCode({
        mobile: form.account
      });
    }
    startCountdown();
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, mode === 'email' ? '邮箱验证码发送失败' : '短信验证码发送失败');
  } finally {
    codeSending.value = false;
  }
}

function validateAccount() {
  const account = form.account.trim();
  if (!account) {
    errorMessage.value = '请输入手机号或邮箱';
    return '';
  }
  if (isMobileAccount(account)) {
    return 'mobile';
  }
  if (isEmailAccount(account)) {
    return 'email';
  }
  errorMessage.value = '请输入正确的手机号或邮箱';
  return '';
}

function isMobileAccount(value: string) {
  return /^1[3-9]\d{9}$/.test(value);
}

function isEmailAccount(value: string) {
  return /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(value);
}

function startCountdown() {
  countdown.value = 60;
  if (countdownTimer) {
    window.clearInterval(countdownTimer);
  }
  countdownTimer = window.setInterval(() => {
    countdown.value -= 1;
    if (countdown.value <= 0 && countdownTimer) {
      window.clearInterval(countdownTimer);
      countdownTimer = undefined;
    }
  }, 1000);
}

function resolveErrorMessage(error: unknown, fallback: string) {
  if (typeof error === 'object' && error && 'code' in error && (error as { code?: string }).code === 'ECONNABORTED') {
    return '请求超时，请检查短信配置或稍后重试';
  }
  if (typeof error === 'object' && error && 'message' in error) {
    const message = (error as { message?: string }).message;
    if (message) {
      return message;
    }
  }
  return fallback;
}
</script>

<style scoped>
.register-page {
  display: grid;
  min-height: 100svh;
  align-content: center;
  gap: clamp(26px, 6vh, 48px);
  padding: clamp(22px, 6vh, 44px) 0 clamp(28px, 7vh, 54px);
}

.register-header {
  position: relative;
  display: grid;
  height: auto;
  place-items: center;
  padding-top: 0;
  color: var(--app-text);
}

.register-header button {
  position: fixed;
  top: clamp(18px, 5vw, 24px);
  left: clamp(16px, 5vw, 20px);
  z-index: 10;
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border: 0;
  background: transparent;
}

.register-header button span {
  width: 18px;
  height: 18px;
  border-bottom: 3px solid var(--app-text);
  border-left: 3px solid var(--app-text);
  opacity: 0.82;
  transform: rotate(45deg);
}

.register-header h1 {
  margin: 0;
  font-size: clamp(22px, 6vw, 28px);
  font-weight: 500;
}

.register-form {
  margin-top: 0;
}

.switch-auth {
  margin: clamp(34px, 8vh, 72px) 0 0;
  text-align: center;
  color: #8e929d;
  font-size: 15px;
}

.switch-auth button {
  border: 0;
  background: transparent;
  color: #6f9cff;
}

@media (max-height: 720px) {
  .register-page {
    align-content: start;
    gap: 22px;
    padding-top: 34px;
  }

  .switch-auth {
    margin-top: 28px;
  }
}

@media (max-width: 360px) {
  .register-page {
    padding-right: 0;
    padding-left: 0;
  }

  .register-header button {
    left: 14px;
  }
}
</style>
