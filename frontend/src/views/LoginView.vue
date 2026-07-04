<template>
  <main class="auth-page login-page" :class="{ 'has-email-code': showEmailCode }">
    <header class="auth-header">
      <button class="auth-back" type="button" aria-label="返回首页" @click="router.push('/home')">
        <span></span>
      </button>
      <h1>登录</h1>
    </header>

    <section class="login-hero" aria-label="云羲AI 登录">
      <div class="brand-logo">
        <img
          v-if="uiIcons.loginLogoUrl"
          class="login-logo-image"
          :src="uiIcons.loginLogoUrl"
          alt="云羲AI"
          @error="uiIcons.loginLogoUrl = ''"
        />
      </div>
    </section>

    <form v-if="hasAvailableLogin" class="auth-form" @submit.prevent="handleSubmit">
      <label v-if="loginMode === 'password'" class="auth-field">
        <input
          v-model.trim="form.username"
          autocomplete="username"
          placeholder="请输入邮箱或手机号"
          type="text"
          @blur="checkAccountStatus"
        />
      </label>

      <label v-else class="auth-field">
        <input
          v-model.trim="form.mobile"
          autocomplete="tel"
          inputmode="tel"
          maxlength="11"
          placeholder="请输入手机号"
          type="tel"
          @blur="checkMobileStatus"
        />
      </label>

      <label class="auth-field auth-field-with-action">
        <input v-model.trim="form.captchaCode" autocomplete="off" maxlength="6" placeholder="请输入图形验证码" type="text" />
        <button class="captcha-image" type="button" :disabled="captchaLoading" @click="() => loadCaptcha()">
          <img v-if="captchaImage" :src="captchaImage" alt="图形验证码" />
          <span v-else>{{ captchaLoading ? '加载中' : '点击刷新' }}</span>
        </button>
      </label>

      <label v-if="loginMode === 'password'" class="auth-field">
        <input
          v-model="form.password"
          type="password"
          autocomplete="current-password"
          placeholder="请输入密码"
        />
      </label>

      <label v-if="loginMode === 'password' && showEmailCode" class="auth-field auth-field-with-action">
        <input v-model.trim="form.emailCode" autocomplete="one-time-code" maxlength="6" placeholder="请输入邮箱验证码" type="text" />
        <button class="field-text-button" type="button" :disabled="emailSending || countdown > 0" @click="sendEmailCode">
          {{ countdown > 0 ? `${countdown}s` : emailSending ? '发送中' : '获取验证码' }}
        </button>
      </label>

      <label v-if="loginMode === 'mobile'" class="auth-field auth-field-with-action">
        <input v-model.trim="form.smsCode" autocomplete="one-time-code" inputmode="numeric" maxlength="6" placeholder="请输入短信验证码" type="text" />
        <button class="field-text-button" type="button" :disabled="smsSending || smsCountdown > 0" @click="sendSmsCode">
          {{ smsCountdown > 0 ? `${smsCountdown}s` : smsSending ? '发送中' : '获取验证码' }}
        </button>
      </label>

      <template v-if="needsMobileRegisterPassword">
        <label class="auth-field">
          <input
            v-model="form.mobilePassword"
            type="password"
            autocomplete="new-password"
            placeholder="请设置登录密码"
          />
        </label>
        <label class="auth-field">
          <input
            v-model="form.mobileConfirmPassword"
            type="password"
            autocomplete="new-password"
            placeholder="请再次输入密码"
          />
        </label>
      </template>

      <div class="auth-links-row">
        <button type="button" @click="router.push('/forgot-password')">忘记密码</button>
        <button type="button" @click="router.push('/register')">注册账号</button>
      </div>

      <p v-if="errorMessage" class="auth-error">{{ errorMessage }}</p>

      <button class="auth-submit" type="submit" :disabled="submitting">
        {{ submitting ? '登录中...' : '登录' }}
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
    </form>

    <form v-else class="auth-form unavailable-login-panel">
      <p>当前暂无可用登录方式</p>
    </form>

    <section v-if="showOtherLogin" class="other-login" aria-label="其他登录方式">
      <div class="section-divider"><span>其他登录方式</span></div>
      <div class="other-login-actions">
        <button v-if="uiIcons.wechatLoginEnabled" type="button" title="暂未开放" :class="{ 'has-image': !!uiIcons.wechatLoginIcon }">
          <img v-if="uiIcons.wechatLoginIcon" :src="uiIcons.wechatLoginIcon" alt="" @error="uiIcons.wechatLoginIcon = ''" />
        </button>
        <button
          v-if="showLoginModeSwitch"
          class="phone-login-button"
          type="button"
          :aria-label="loginMode === 'mobile' ? '账号登录' : '手机登录'"
          @click="switchLoginMode(loginMode === 'mobile' ? 'password' : 'mobile')"
        >
          <img
            v-if="loginModeIcon"
            :src="loginModeIcon"
            :alt="loginMode === 'mobile' ? '账号登录' : '手机登录'"
            @error="clearLoginModeIcon"
          />
        </button>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { RouterLink, useRoute, useRouter } from 'vue-router';
import {
  getAccountStatus,
  getCaptcha,
  login as loginApi,
  mobileLogin,
  sendSmsLoginCode
} from '@/api/auth';
import { getUiIconConfig, type UiIconConfig } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();
const appCache = useAppCacheStore();
const loginMode = ref<'password' | 'mobile'>('password');
const agreed = ref(false);
const captchaId = ref('');
const captchaImage = ref('');
const captchaLoading = ref(false);
const submitting = ref(false);
const emailSending = ref(false);
const smsSending = ref(false);
const showEmailCode = ref(false);
const accountChecked = ref(false);
const mobileChecked = ref(false);
const mobileExists = ref(false);
const countdown = ref(0);
const smsCountdown = ref(0);
const errorMessage = ref('');
let countdownTimer: number | undefined;
let smsCountdownTimer: number | undefined;
const form = reactive({
  username: '',
  mobile: '',
  captchaCode: '',
  emailCode: '',
  smsCode: '',
  password: '',
  mobilePassword: '',
  mobileConfirmPassword: ''
});
const uiIcons = reactive({
  loginLogoUrl: '',
  passwordLoginEnabled: true,
  mobileLoginEnabled: true,
  wechatLoginEnabled: true,
  wechatLoginIcon: '',
  accountLoginIcon: '',
  mobileLoginIcon: ''
});
const needsMobileRegisterPassword = computed(() => false);
const loginModeIcon = computed(() => loginMode.value === 'mobile' ? uiIcons.accountLoginIcon : uiIcons.mobileLoginIcon);
const hasAvailableLogin = computed(() => uiIcons.passwordLoginEnabled || uiIcons.mobileLoginEnabled);
const showLoginModeSwitch = computed(() => {
  return loginMode.value === 'mobile' ? uiIcons.passwordLoginEnabled : uiIcons.mobileLoginEnabled;
});
const showOtherLogin = computed(() => uiIcons.wechatLoginEnabled || showLoginModeSwitch.value);

appCache.hydrate();
applyCachedUiIcons();

onMounted(() => {
  loadCaptcha();
  loadUiIcons();
});

onBeforeUnmount(() => {
  if (countdownTimer) {
    window.clearInterval(countdownTimer);
  }
  if (smsCountdownTimer) {
    window.clearInterval(smsCountdownTimer);
  }
});

watch(() => form.username, () => {
  showEmailCode.value = false;
  accountChecked.value = false;
  form.emailCode = '';
});

watch(() => form.mobile, () => {
  mobileChecked.value = false;
  mobileExists.value = false;
  form.smsCode = '';
  form.mobilePassword = '';
  form.mobileConfirmPassword = '';
});

async function loadCaptcha(clearMessage = true) {
  captchaLoading.value = true;
  if (clearMessage) {
    errorMessage.value = '';
  }
  try {
    const result = await getCaptcha();
    captchaId.value = result.data.captchaId;
    captchaImage.value = result.data.imageBase64;
    form.captchaCode = '';
  } catch {
    captchaId.value = '';
    captchaImage.value = '';
    errorMessage.value = '图形验证码加载失败，请确认后端服务已启动';
  } finally {
    captchaLoading.value = false;
  }
}

async function loadUiIcons() {
  try {
    const result = await getUiIconConfig();
    applyUiIcons(result.data);
    appCache.set('ui-icons', result.data);
  } catch {
    uiIcons.loginLogoUrl = '';
    uiIcons.passwordLoginEnabled = true;
    uiIcons.mobileLoginEnabled = true;
    uiIcons.wechatLoginEnabled = true;
    uiIcons.wechatLoginIcon = '';
    uiIcons.accountLoginIcon = '';
    uiIcons.mobileLoginIcon = '';
    normalizeLoginMode();
  }
}

function applyCachedUiIcons() {
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  if (cachedIcons) {
    applyUiIcons(cachedIcons);
  }
}

function applyUiIcons(config: Partial<UiIconConfig>) {
  uiIcons.loginLogoUrl = config.loginLogoUrl || '';
  uiIcons.passwordLoginEnabled = config.passwordLoginEnabled !== false;
  uiIcons.mobileLoginEnabled = config.mobileLoginEnabled !== false;
  uiIcons.wechatLoginEnabled = config.wechatLoginEnabled !== false;
  uiIcons.wechatLoginIcon = config.wechatLoginIcon || '';
  uiIcons.accountLoginIcon = config.accountLoginIcon || '';
  uiIcons.mobileLoginIcon = config.mobileLoginIcon || '';
  normalizeLoginMode();
}

function normalizeLoginMode() {
  if (loginMode.value === 'password' && !uiIcons.passwordLoginEnabled && uiIcons.mobileLoginEnabled) {
    loginMode.value = 'mobile';
    return;
  }
  if (loginMode.value === 'mobile' && !uiIcons.mobileLoginEnabled && uiIcons.passwordLoginEnabled) {
    loginMode.value = 'password';
  }
}

function clearLoginModeIcon() {
  if (loginMode.value === 'mobile') {
    uiIcons.accountLoginIcon = '';
  } else {
    uiIcons.mobileLoginIcon = '';
  }
}

async function handleSubmit() {
  if (loginMode.value === 'mobile') {
    await handleMobileSubmit();
    return;
  }
  if (!uiIcons.passwordLoginEnabled) {
    errorMessage.value = '账号登录已停用';
    return;
  }
  if (!form.username) {
    errorMessage.value = '请输入邮箱或手机号';
    return;
  }
  if (!isEmailAccount(form.username) && !isMobileAccount(form.username)) {
    errorMessage.value = '请输入正确的邮箱或手机号';
    return;
  }
  if (!form.password) {
    errorMessage.value = '请输入密码';
    return;
  }
  if (!agreed.value) {
    errorMessage.value = '请先阅读并同意隐私政策和服务协议';
    return;
  }
  const statusReady = await ensureAccountStatus();
  if (!statusReady) {
    return;
  }
  if (!showEmailCode.value && !form.captchaCode) {
    errorMessage.value = '请输入图形验证码';
    return;
  }
  if (!showEmailCode.value && !captchaId.value) {
    errorMessage.value = '请先获取图形验证码';
    return;
  }
  submitting.value = true;
  errorMessage.value = '';
  try {
    const result = await loginApi({
      username: form.username,
      password: form.password,
      captchaId: captchaId.value,
      captchaCode: form.captchaCode
    });
    authStore.setSession(result.data.token, result.data.user);
    const redirect = safeRedirect(typeof route.query.redirect === 'string' ? route.query.redirect : '/home');
    router.replace(redirect);
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '登录失败，请检查邮箱/手机号、密码和验证码');
    await loadCaptcha(false);
  } finally {
    submitting.value = false;
  }
}

async function handleMobileSubmit() {
  if (!uiIcons.mobileLoginEnabled) {
    errorMessage.value = '手机验证码登录已停用';
    return;
  }
  if (!form.mobile) {
    errorMessage.value = '请输入手机号';
    return;
  }
  if (!form.smsCode) {
    errorMessage.value = '请输入短信验证码';
    return;
  }
  const statusReady = await ensureMobileStatus();
  if (!statusReady) {
    return;
  }
  if (!agreed.value) {
    errorMessage.value = '请先阅读并同意隐私政策和服务协议';
    return;
  }

  submitting.value = true;
  errorMessage.value = '';
  try {
    const result = await mobileLogin({
      mobile: form.mobile,
      smsCode: form.smsCode,
      password: needsMobileRegisterPassword.value ? form.mobilePassword : undefined,
      confirmPassword: needsMobileRegisterPassword.value ? form.mobileConfirmPassword : undefined
    });
    authStore.setSession(result.data.token, result.data.user);
    const redirect = safeRedirect(typeof route.query.redirect === 'string' ? route.query.redirect : '/home');
    router.replace(redirect);
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '手机验证码登录失败');
    await loadCaptcha(false);
  } finally {
    submitting.value = false;
  }
}

async function checkAccountStatus() {
  if (!form.username) {
    showEmailCode.value = false;
    accountChecked.value = false;
    return false;
  }
  if (!isEmailAccount(form.username) && !isMobileAccount(form.username)) {
    showEmailCode.value = false;
    accountChecked.value = false;
    errorMessage.value = '请输入正确的邮箱或手机号';
    return false;
  }
  try {
    const result = await getAccountStatus(form.username);
    showEmailCode.value = false;
    accountChecked.value = true;
    if (!result.data.exists) {
      errorMessage.value = result.data.email ? '该邮箱尚未注册，请先注册账号' : '该手机号尚未注册，请先注册账号';
      return false;
    }
    return true;
  } catch {
    showEmailCode.value = false;
    accountChecked.value = false;
    return false;
  }
}

async function checkMobileStatus() {
  if (!form.mobile) {
    mobileChecked.value = false;
    mobileExists.value = false;
    return false;
  }
  try {
    const result = await getAccountStatus(form.mobile);
    mobileExists.value = !!result.data.exists;
    mobileChecked.value = true;
    if (!result.data.exists) {
      errorMessage.value = '该手机号尚未注册，请先注册账号';
      return false;
    }
    return true;
  } catch {
    mobileChecked.value = false;
    mobileExists.value = false;
    return false;
  }
}

async function ensureAccountStatus() {
  if (accountChecked.value) {
    return true;
  }
  const checked = await checkAccountStatus();
  if (!checked) {
    errorMessage.value = errorMessage.value || '请输入正确的邮箱或手机号';
  }
  return checked;
}

async function ensureMobileStatus() {
  if (mobileChecked.value) {
    return true;
  }
  const checked = await checkMobileStatus();
  if (!checked) {
    errorMessage.value = errorMessage.value || '请输入正确的手机号';
  }
  return checked;
}

async function sendEmailCode() {
  router.push({ path: '/register', query: { mode: 'email' } });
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

async function sendSmsCode() {
  if (!form.mobile) {
    errorMessage.value = '请输入手机号';
    return;
  }
  if (!form.captchaCode) {
    errorMessage.value = '请输入图形验证码';
    return;
  }
  if (!captchaId.value) {
    errorMessage.value = '请先获取图形验证码';
    return;
  }
  const statusReady = await ensureMobileStatus();
  if (!statusReady) {
    return;
  }
  smsSending.value = true;
  errorMessage.value = '';
  try {
    await sendSmsLoginCode({
      mobile: form.mobile,
      captchaId: captchaId.value,
      captchaCode: form.captchaCode
    });
    startSmsCountdown();
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '短信验证码发送失败');
    await loadCaptcha(false);
  } finally {
    smsSending.value = false;
  }
}

function startSmsCountdown() {
  smsCountdown.value = 60;
  if (smsCountdownTimer) {
    window.clearInterval(smsCountdownTimer);
  }
  smsCountdownTimer = window.setInterval(() => {
    smsCountdown.value -= 1;
    if (smsCountdown.value <= 0 && smsCountdownTimer) {
      window.clearInterval(smsCountdownTimer);
      smsCountdownTimer = undefined;
    }
  }, 1000);
}

async function switchLoginMode(mode: 'password' | 'mobile') {
  if (mode === 'password' && !uiIcons.passwordLoginEnabled) {
    return;
  }
  if (mode === 'mobile' && !uiIcons.mobileLoginEnabled) {
    return;
  }
  loginMode.value = mode;
  errorMessage.value = '';
  form.captchaCode = '';
  if (mode === 'password') {
    form.smsCode = '';
    form.mobilePassword = '';
    form.mobileConfirmPassword = '';
  } else {
    showEmailCode.value = false;
    accountChecked.value = false;
    form.emailCode = '';
  }
  await loadCaptcha(false);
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

// 安全修复：校验 redirect 必须是同站相对路径，防 //evil.com 开放重定向钓鱼
function safeRedirect(value: string) {
  if (!value || !value.startsWith('/') || value.startsWith('//')) {
    return '/home';
  }
  return value;
}

function isEmailAccount(account: string) {
  return /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(account);
}

function isMobileAccount(account: string) {
  return /^1[3-9]\d{9}$/.test(account);
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100svh;
  flex-direction: column;
  padding-bottom: 48px;
}

.login-hero {
  display: grid;
  min-height: clamp(160px, 28vh, 248px);
  place-items: end center;
  padding-bottom: clamp(28px, 7vh, 56px);
}

.brand-logo {
  display: grid;
  width: clamp(82px, 24vw, 112px);
  height: clamp(82px, 24vw, 112px);
  place-items: center;
  background: transparent;
  box-shadow: none;
}

.brand-logo img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.login-logo-image {
  filter: brightness(0);
}

.unavailable-login-panel {
  display: grid;
  min-height: 96px;
  place-items: center;
  color: var(--app-text-muted);
  font-size: 16px;
}

.unavailable-login-panel p {
  margin: 0;
}

.login-page.has-email-code :deep(.auth-form) {
  gap: 14px;
}

.login-page.has-email-code :deep(.agreement-row) {
  margin-top: 14px;
}

.login-page :deep(.other-login) {
  margin-top: auto;
  padding-top: clamp(32px, 6vh, 64px);
}

@media (prefers-color-scheme: dark) {
  .login-logo-image {
    filter: none;
  }
}

@media (max-height: 720px) {
  .login-page {
    padding-bottom: 32px;
  }

  .login-hero {
    min-height: 132px;
    padding-bottom: 24px;
  }

  .login-page :deep(.other-login) {
    padding-top: 24px;
  }
}

</style>

