<template>
  <main class="auth-page forgot-page">
    <header class="auth-header">
      <button class="auth-back" type="button" aria-label="返回登录" @click="router.push('/login')">
        <span></span>
      </button>
      <h1>忘记密码</h1>
    </header>

    <form class="auth-form forgot-form" @submit.prevent="submitReset">
      <label class="auth-field">
        <input v-model.trim="form.email" autocomplete="username" placeholder="请输入绑定邮箱或者手机号" type="text" />
      </label>

      <label class="auth-field auth-field-with-action">
        <input v-model.trim="form.captchaCode" autocomplete="off" maxlength="6" placeholder="请输入图形验证码" type="text" />
        <button class="captcha-image" type="button" :disabled="captchaLoading" @click="refreshCaptcha">
          <img v-if="captchaImage" :src="captchaImage" alt="图形验证码" />
          <span v-else>{{ captchaLoading ? '加载中' : '点击刷新' }}</span>
        </button>
      </label>

      <label class="auth-field auth-field-with-action">
        <input v-model.trim="form.verifyCode" autocomplete="one-time-code" maxlength="6" :placeholder="verifyCodePlaceholder" type="text" />
        <button class="field-text-button" type="button" :disabled="codeSending || countdown > 0" @click="sendResetCode">
          {{ countdown > 0 ? `${countdown}s` : codeSending ? '发送中' : '获取验证码' }}
        </button>
      </label>

      <label class="auth-field">
        <input v-model="form.newPassword" autocomplete="new-password" placeholder="请输入新密码，8-16位" type="password" />
      </label>

      <label class="auth-field">
        <input v-model="form.confirmPassword" autocomplete="new-password" placeholder="请再次输入新密码" type="password" />
      </label>

      <p v-if="successMessage" class="auth-success">{{ successMessage }}</p>
      <p v-if="errorMessage" class="auth-error">{{ errorMessage }}</p>

      <button class="auth-submit" type="submit" :disabled="submitting">
        {{ submitting ? '提交中...' : '重置密码' }}
      </button>
    </form>
  </main>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { getCaptcha, mobileResetPassword, resetPassword, sendResetPasswordCode, sendSmsResetPasswordCode } from '@/api/auth';

const router = useRouter();
const captchaId = ref('');
const captchaImage = ref('');
const captchaLoading = ref(false);
const codeSending = ref(false);
const submitting = ref(false);
const countdown = ref(0);
const errorMessage = ref('');
const successMessage = ref('');
let countdownTimer: number | undefined;

const form = reactive({
  email: '',
  captchaCode: '',
  verifyCode: '',
  newPassword: '',
  confirmPassword: ''
});

const resetMode = computed<'mobile' | 'email' | ''>(() => {
  const account = form.email.trim();
  if (isMobileAccount(account)) {
    return 'mobile';
  }
  if (isEmailAccount(account)) {
    return 'email';
  }
  return '';
});
const verifyCodePlaceholder = computed(() => resetMode.value === 'mobile' ? '请输入短信验证码' : '请输入邮箱验证码');

onMounted(() => loadCaptcha(true));

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer);
  }
});

async function loadCaptcha(clearInput = false) {
  captchaLoading.value = true;
  errorMessage.value = '';
  try {
    const result = await getCaptcha();
    captchaId.value = result.data.captchaId;
    captchaImage.value = result.data.imageBase64;
    if (clearInput) {
      form.captchaCode = '';
    }
  } catch {
    captchaId.value = '';
    captchaImage.value = '';
    errorMessage.value = '图形验证码加载失败，请确认后端服务已启动';
  } finally {
    captchaLoading.value = false;
  }
}

function refreshCaptcha() {
  loadCaptcha(true);
}

async function sendResetCode() {
  errorMessage.value = '';
  successMessage.value = '';
  const mode = validateAccountAndCaptcha();
  if (!mode) {
    return;
  }
  codeSending.value = true;
  try {
    if (mode === 'mobile') {
      await sendSmsResetPasswordCode({
        mobile: form.email,
        captchaId: captchaId.value,
        captchaCode: form.captchaCode
      });
    } else {
      await sendResetPasswordCode({
        email: form.email,
        captchaId: captchaId.value,
        captchaCode: form.captchaCode
      });
    }
    successMessage.value = mode === 'mobile' ? '短信验证码已发送' : '邮箱验证码已发送';
    startCountdown();
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, mode === 'mobile' ? '短信验证码发送失败' : '邮箱验证码发送失败');
  } finally {
    codeSending.value = false;
  }
}

async function submitReset() {
  errorMessage.value = '';
  successMessage.value = '';
  const mode = validateAccountOnly();
  if (!mode) {
    return;
  }
  if (!form.verifyCode) {
    errorMessage.value = mode === 'mobile' ? '请输入短信验证码' : '请输入邮箱验证码';
    return;
  }
  if (!form.newPassword) {
    errorMessage.value = '请输入新密码';
    return;
  }
  if (form.newPassword !== form.confirmPassword) {
    errorMessage.value = '两次输入的新密码不一致';
    return;
  }
  submitting.value = true;
  try {
    if (mode === 'mobile') {
      await mobileResetPassword({
        mobile: form.email,
        smsCode: form.verifyCode,
        newPassword: form.newPassword,
        confirmPassword: form.confirmPassword
      });
    } else {
      await resetPassword({
        email: form.email,
        emailCode: form.verifyCode,
        newPassword: form.newPassword,
        confirmPassword: form.confirmPassword
      });
    }
    successMessage.value = '密码已重置，请返回登录';
    window.setTimeout(() => router.push('/login'), 800);
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '密码重置失败');
  } finally {
    submitting.value = false;
  }
}

function validateAccountAndCaptcha() {
  const mode = validateAccountOnly();
  if (!mode) {
    return '';
  }
  if (!captchaId.value) {
    errorMessage.value = '请先获取图形验证码';
    return '';
  }
  if (!form.captchaCode) {
    errorMessage.value = '请输入图形验证码';
    return '';
  }
  return mode;
}

function validateAccountOnly() {
  const account = form.email.trim();
  if (!account) {
    errorMessage.value = '请输入绑定邮箱或者手机号';
    return '';
  }
  if (isMobileAccount(account)) {
    return 'mobile';
  }
  if (isEmailAccount(account)) {
    return 'email';
  }
  errorMessage.value = '请输入正确的邮箱或手机号';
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
.forgot-page {
  padding-bottom: 48px;
}

.forgot-form {
  margin-top: 168px;
}

.auth-success {
  min-height: 22px;
  margin: -4px 4px 0;
  color: var(--app-success);
  font-size: 14px;
  line-height: 1.55;
}

@media (max-width: 480px) {
  .forgot-form {
    margin-top: 96px;
  }
}
</style>
