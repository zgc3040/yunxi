<template>
  <MobileLayout :show-tabbar="false">
    <div class="settings-page">
      <main class="settings-content">
        <section class="profile-card">
          <button class="avatar" :class="{ 'has-avatar': !!user?.avatarUrl }" type="button" :disabled="uploadingAvatar" @click="chooseAvatar">
            <img v-if="user?.avatarUrl" :src="user.avatarUrl" alt="头像" />
            <span v-else aria-hidden="true"></span>
            <input ref="avatarInput" type="file" accept="image/*" @change="submitAvatar" />
          </button>
          <p v-if="avatarMessage" class="avatar-message">{{ avatarMessage }}</p>

          <button class="info-row" type="button" @click="openUsernameDialog">
            <span>用户名</span>
            <strong>{{ user?.username || '未登录' }}</strong>
            <i aria-hidden="true"></i>
          </button>
          <button class="info-row" type="button" @click="openEmailDialog">
            <span>邮箱</span>
            <strong>{{ displayEmail }}</strong>
            <i aria-hidden="true"></i>
          </button>
          <button class="info-row" type="button" @click="openMobileDialog">
            <span>手机号</span>
            <strong>{{ displayMobile }}</strong>
            <i aria-hidden="true"></i>
          </button>
          <button v-if="isAgentUser" class="info-row" type="button" @click="openAlipayDialog">
            <span>支付宝收款账户</span>
            <strong>{{ displayAlipay }}</strong>
            <i aria-hidden="true"></i>
          </button>
          <div class="info-row static-row">
            <span>注册时间</span>
            <strong>{{ user?.createdAt || '-' }}</strong>
          </div>
        </section>

        <section class="simple-panel">
          <button type="button" @click="openPasswordDialog">
            <span>修改密码</span>
            <i aria-hidden="true"></i>
          </button>
        </section>

        <button v-if="authStore.isLoggedIn" class="logout-button" type="button" @click="logout">
          退出登录
        </button>
      </main>

      <div v-if="showPasswordDialog" class="dialog-mask" @click.self="showPasswordDialog = false">
        <form class="password-dialog" @submit.prevent="submitPassword">
          <h2>修改密码</h2>
          <input v-model="passwordForm.oldPassword" type="password" placeholder="请输入原密码" />
          <input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" />
          <input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码" />
          <p v-if="passwordSuccess" class="dialog-success">{{ passwordSuccess }}</p>
          <p v-if="passwordError">{{ passwordError }}</p>
          <div class="dialog-actions">
            <button type="button" @click="showPasswordDialog = false">取消</button>
            <button type="submit" :disabled="submittingPassword">{{ submittingPassword ? '保存中' : '保存' }}</button>
          </div>
        </form>
      </div>

      <div v-if="showUsernameDialog" class="dialog-mask" @click.self="showUsernameDialog = false">
        <form class="password-dialog" @submit.prevent="submitUsername">
          <h2>修改用户名</h2>
          <input v-model.trim="usernameForm.username" maxlength="20" placeholder="请输入用户名" />
          <p v-if="usernameError">{{ usernameError }}</p>
          <div class="dialog-actions">
            <button type="button" @click="showUsernameDialog = false">取消</button>
            <button type="submit" :disabled="submittingUsername">{{ submittingUsername ? '保存中' : '保存' }}</button>
          </div>
        </form>
      </div>

      <div v-if="showEmailDialog" class="dialog-mask" @click.self="showEmailDialog = false">
        <form class="password-dialog" @submit.prevent="submitEmail">
          <h2>{{ user?.email ? '更换邮箱' : '绑定邮箱' }}</h2>
          <input v-model.trim="emailForm.email" type="email" placeholder="请输入新邮箱" />
          <div class="code-row">
            <input v-model.trim="emailForm.emailCode" inputmode="numeric" maxlength="6" placeholder="请输入邮箱验证码" />
            <button type="button" :disabled="sendingEmailCode || emailCountdown > 0" @click="sendEmailCode">
              {{ emailCountdown > 0 ? `${emailCountdown}s` : sendingEmailCode ? '发送中' : '获取验证码' }}
            </button>
          </div>
          <p v-if="emailSuccess" class="dialog-success">{{ emailSuccess }}</p>
          <p v-if="emailError">{{ emailError }}</p>
          <div class="dialog-actions">
            <button type="button" @click="showEmailDialog = false">取消</button>
            <button type="submit" :disabled="submittingEmail">{{ submittingEmail ? '保存中' : '保存' }}</button>
          </div>
          <button v-if="user?.email" class="danger-link" type="button" @click="openUnbindEmailDialog">
            解绑邮箱
          </button>
        </form>
      </div>

      <div v-if="showMobileDialog" class="dialog-mask" @click.self="showMobileDialog = false">
        <form class="password-dialog" @submit.prevent="submitMobile">
          <h2>{{ user?.mobile ? '更换手机号' : '绑定手机号' }}</h2>
          <input v-model.trim="mobileForm.mobile" inputmode="tel" maxlength="11" placeholder="请输入新手机号" />
          <div class="captcha-row">
            <input v-model.trim="mobileForm.captchaCode" maxlength="4" placeholder="请输入图形验证码" />
            <button class="captcha-image" type="button" :disabled="captchaLoading" @click="loadCaptcha">
              <img v-if="captcha.imageBase64" :src="captcha.imageBase64" alt="图形验证码" />
              <span v-else>{{ captchaLoading ? '加载中' : '点击刷新' }}</span>
            </button>
          </div>
          <div class="code-row">
            <input v-model.trim="mobileForm.smsCode" inputmode="numeric" maxlength="6" placeholder="请输入短信验证码" />
            <button type="button" :disabled="sendingMobileCode || mobileCountdown > 0" @click="sendMobileCode">
              {{ mobileCountdown > 0 ? `${mobileCountdown}s` : sendingMobileCode ? '发送中' : '获取验证码' }}
            </button>
          </div>
          <p v-if="mobileSuccess" class="dialog-success">{{ mobileSuccess }}</p>
          <p v-if="mobileError">{{ mobileError }}</p>
          <div class="dialog-actions">
            <button type="button" @click="showMobileDialog = false">取消</button>
            <button type="submit" :disabled="submittingMobile">{{ submittingMobile ? '保存中' : '保存' }}</button>
          </div>
        </form>
      </div>

      <div v-if="showAlipayDialog" class="dialog-mask" @click.self="showAlipayDialog = false">
        <form class="password-dialog" @submit.prevent="submitAlipay">
          <h2>绑定支付宝收款账户</h2>
          <input v-model.trim="alipayForm.realName" maxlength="50" placeholder="请输入收款姓名" />
          <input v-model.trim="alipayForm.account" maxlength="100" placeholder="请输入支付宝账号" />
          <p v-if="alipaySuccess" class="dialog-success">{{ alipaySuccess }}</p>
          <p v-if="alipayError">{{ alipayError }}</p>
          <div class="dialog-actions">
            <button type="button" @click="showAlipayDialog = false">取消</button>
            <button type="submit" :disabled="submittingAlipay">{{ submittingAlipay ? '保存中' : '保存' }}</button>
          </div>
        </form>
      </div>

      <div v-if="showUnbindEmailDialog" class="dialog-mask" @click.self="showUnbindEmailDialog = false">
        <form class="password-dialog" @submit.prevent="submitUnbindEmail">
          <h2>解绑邮箱</h2>
          <input :value="user?.email" type="email" disabled />
          <div class="captcha-row">
            <input v-model.trim="unbindForm.captchaCode" maxlength="4" placeholder="请输入图形验证码" />
            <button class="captcha-image" type="button" :disabled="captchaLoading" @click="loadCaptcha">
              <img v-if="captcha.imageBase64" :src="captcha.imageBase64" alt="图形验证码" />
              <span v-else>{{ captchaLoading ? '加载中' : '点击刷新' }}</span>
            </button>
          </div>
          <div class="code-row">
            <input v-model.trim="unbindForm.emailCode" inputmode="numeric" maxlength="6" placeholder="请输入邮箱验证码" />
            <button type="button" :disabled="sendingUnbindCode || unbindCountdown > 0" @click="sendUnbindCode">
              {{ unbindCountdown > 0 ? `${unbindCountdown}s` : sendingUnbindCode ? '发送中' : '获取验证码' }}
            </button>
          </div>
          <p v-if="unbindSuccess" class="dialog-success">{{ unbindSuccess }}</p>
          <p v-if="unbindError">{{ unbindError }}</p>
          <div class="dialog-actions">
            <button type="button" @click="showUnbindEmailDialog = false">取消</button>
            <button type="submit" :disabled="submittingUnbind">{{ submittingUnbind ? '解绑中' : '确认解绑' }}</button>
          </div>
        </form>
      </div>
    </div>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getCaptcha } from '@/api/auth';
import {
  bindEmail,
  bindMobile,
  changePassword,
  getUserCenter,
  sendBindEmailCode,
  sendBindMobileCode,
  sendUnbindEmailCode,
  unbindEmail,
  updateAlipayAccount,
  updateAvatar,
  updateUsername
} from '@/api/user';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore, type AuthUserState } from '@/stores/auth';

const router = useRouter();
const authStore = useAuthStore();
const appCache = useAppCacheStore();
const user = ref<AuthUserState | null>(authStore.user);
const agentActive = ref(authStore.user?.isAgent === 1);
const showPasswordDialog = ref(false);
const showUsernameDialog = ref(false);
const showEmailDialog = ref(false);
const showMobileDialog = ref(false);
const showAlipayDialog = ref(false);
const showUnbindEmailDialog = ref(false);
const submittingPassword = ref(false);
const submittingUsername = ref(false);
const submittingEmail = ref(false);
const submittingMobile = ref(false);
const submittingAlipay = ref(false);
const submittingUnbind = ref(false);
const sendingEmailCode = ref(false);
const sendingMobileCode = ref(false);
const sendingUnbindCode = ref(false);
const captchaLoading = ref(false);
const emailCountdown = ref(0);
const mobileCountdown = ref(0);
const unbindCountdown = ref(0);
const passwordError = ref('');
const passwordSuccess = ref('');
const usernameError = ref('');
const emailError = ref('');
const emailSuccess = ref('');
const mobileError = ref('');
const mobileSuccess = ref('');
const alipayError = ref('');
const alipaySuccess = ref('');
const unbindError = ref('');
const unbindSuccess = ref('');
const avatarInput = ref<HTMLInputElement | null>(null);
const uploadingAvatar = ref(false);
const avatarMessage = ref('');
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
});
const usernameForm = ref({
  username: ''
});
const emailForm = ref({
  email: '',
  emailCode: ''
});
const mobileForm = ref({
  mobile: '',
  smsCode: '',
  captchaCode: ''
});
const alipayForm = ref({
  realName: '',
  account: ''
});
const unbindForm = ref({
  emailCode: '',
  captchaCode: ''
});
const captcha = ref({
  captchaId: '',
  imageBase64: ''
});
let emailCountdownTimer: number | undefined;
let mobileCountdownTimer: number | undefined;
let unbindCountdownTimer: number | undefined;

const displayEmail = computed(() => user.value?.email || '未绑定');
const displayMobile = computed(() => user.value?.mobile || '未绑定');
const isAgentUser = computed(() => user.value?.isAgent === 1 || agentActive.value);
const displayAlipay = computed(() => {
  if (!user.value?.alipayAccount) {
    return '未绑定';
  }
  return `${user.value.alipayRealName || ''} ${maskAccount(user.value.alipayAccount)}`.trim();
});

onMounted(() => {
  appCache.hydrate();
  applyCachedProfile();
  loadProfile();
});

onUnmounted(() => {
  window.clearInterval(emailCountdownTimer);
  window.clearInterval(mobileCountdownTimer);
  window.clearInterval(unbindCountdownTimer);
});

async function loadProfile() {
  if (!authStore.isLoggedIn) {
    return;
  }
  try {
    const result = await getUserCenter();
    if (result.data.user) {
      user.value = result.data.user;
      authStore.setUser(result.data.user);
      appCache.set(`user-center:${result.data.user.id}`, result.data);
    }
    agentActive.value = result.data.agent?.active === 1 || result.data.user?.isAgent === 1;
  } catch {
    // 保留当前本地用户信息，避免返回设置页时闪成空状态。
  }
}

function applyCachedProfile() {
  const userId = authStore.user?.id;
  const cachedCenter = userId ? appCache.get<{ user?: AuthUserState; agent?: { active?: number } }>(`user-center:${userId}`) : null;
  if (cachedCenter?.user) {
    user.value = cachedCenter.user;
    agentActive.value = cachedCenter.user.isAgent === 1 || cachedCenter.agent?.active === 1;
  }
}

function openUsernameDialog() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/settings' } });
    return;
  }
  usernameError.value = '';
  usernameForm.value = { username: user.value?.username || '' };
  showUsernameDialog.value = true;
}

function chooseAvatar() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/settings' } });
    return;
  }
  avatarMessage.value = '';
  avatarInput.value?.click();
}

async function submitAvatar(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) {
    return;
  }
  if (!isImageFile(file)) {
    avatarMessage.value = '请选择图片文件';
    input.value = '';
    return;
  }
  uploadingAvatar.value = true;
  avatarMessage.value = file.size > 1024 * 1024 ? '头像压缩中' : '头像上传中';
  try {
    const avatarFile = await compressAvatarImage(file);
    avatarMessage.value = '头像上传中';
    const result = await updateAvatar(avatarFile);
    user.value = result.data;
    authStore.setUser(result.data);
    avatarMessage.value = '头像已更新';
  } catch (error: any) {
    avatarMessage.value = error?.message || '头像上传失败';
  } finally {
    uploadingAvatar.value = false;
    input.value = '';
  }
}

async function compressAvatarImage(file: File) {
  const image = await loadAvatarSource(file);
  const imageWidth = image.width;
  const imageHeight = image.height;
  const size = Math.min(imageWidth, imageHeight);
  const sourceX = Math.max(0, (imageWidth - size) / 2);
  const sourceY = Math.max(0, (imageHeight - size) / 2);
  const targetSize = 640;
  const canvas = document.createElement('canvas');
  canvas.width = targetSize;
  canvas.height = targetSize;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('当前浏览器不支持头像压缩');
  }
  ctx.fillStyle = '#ffffff';
  ctx.fillRect(0, 0, targetSize, targetSize);
  ctx.drawImage(image.source, sourceX, sourceY, size, size, 0, 0, targetSize, targetSize);
  image.close?.();
  const blob = await canvasToBlob(canvas, 0.78);
  return new File([blob], 'avatar.jpg', { type: 'image/jpeg' });
}

function isImageFile(file: File) {
  if (file.type && file.type.toLowerCase().startsWith('image/')) {
    return true;
  }
  return /\.(jpe?g|png|webp|gif|bmp)$/i.test(file.name || '');
}

async function loadAvatarSource(file: File): Promise<{
  source: CanvasImageSource;
  width: number;
  height: number;
  close?: () => void;
}> {
  const bitmapLoader = window.createImageBitmap as typeof window.createImageBitmap | undefined;
  if (bitmapLoader) {
    try {
      const bitmap = await bitmapLoader(file, {
        resizeWidth: 2048,
        resizeHeight: 2048,
        resizeQuality: 'high'
      } as ImageBitmapOptions);
      return {
        source: bitmap,
        width: bitmap.width,
        height: bitmap.height,
        close: () => bitmap.close()
      };
    } catch {
      // 部分手机浏览器不支持用 createImageBitmap 读取相册图片，继续走 img 兼容方案。
    }
  }
  const image = await loadLocalImage(file);
  return {
    source: image,
    width: image.naturalWidth || image.width,
    height: image.naturalHeight || image.height
  };
}

function loadLocalImage(file: File) {
  return new Promise<HTMLImageElement>((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const image = new Image();
    image.onload = () => {
      URL.revokeObjectURL(url);
      resolve(image);
    };
    image.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error('头像图片读取失败，请换一张图片或先截图后上传'));
    };
    image.src = url;
  });
}

function canvasToBlob(canvas: HTMLCanvasElement, quality: number) {
  return new Promise<Blob>((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (!blob) {
        reject(new Error('头像压缩失败'));
        return;
      }
      resolve(blob);
    }, 'image/jpeg', quality);
  });
}

function openEmailDialog() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/settings' } });
    return;
  }
  emailError.value = '';
  emailSuccess.value = '';
  emailForm.value = { email: '', emailCode: '' };
  showEmailDialog.value = true;
}

async function openUnbindEmailDialog() {
  showEmailDialog.value = false;
  unbindError.value = '';
  unbindSuccess.value = '';
  unbindForm.value = { emailCode: '', captchaCode: '' };
  showUnbindEmailDialog.value = true;
  await loadCaptcha();
}

async function openMobileDialog() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/settings' } });
    return;
  }
  mobileError.value = '';
  mobileSuccess.value = '';
  mobileForm.value = { mobile: '', smsCode: '', captchaCode: '' };
  showMobileDialog.value = true;
  await loadCaptcha();
}

function openAlipayDialog() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/settings' } });
    return;
  }
  if (!isAgentUser.value) {
    return;
  }
  alipayError.value = '';
  alipaySuccess.value = '';
  alipayForm.value = {
    realName: user.value?.alipayRealName || '',
    account: user.value?.alipayAccount || ''
  };
  showAlipayDialog.value = true;
}

function openPasswordDialog() {
  passwordError.value = '';
  passwordSuccess.value = '';
  passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' };
  showPasswordDialog.value = true;
  if (!authStore.isLoggedIn) {
    passwordError.value = '当前登录状态已失效，请重新登录后修改密码';
  }
}

async function submitPassword() {
  passwordError.value = '';
  passwordSuccess.value = '';
  if (!authStore.isLoggedIn) {
    passwordError.value = '当前登录状态已失效，请重新登录后修改密码';
    return;
  }
  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    passwordError.value = '两次输入的新密码不一致';
    return;
  }
  submittingPassword.value = true;
  try {
    await changePassword(passwordForm.value);
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' };
    passwordSuccess.value = '密码已修改';
  } catch (error: any) {
    passwordError.value = error?.message || '密码修改失败';
  } finally {
    submittingPassword.value = false;
  }
}

async function submitUsername() {
  usernameError.value = '';
  const username = usernameForm.value.username.trim().toLowerCase();
  if (!username) {
    usernameError.value = '请输入用户名';
    return;
  }
  if (!/^[a-z0-9_]{4,20}$/.test(username)) {
    usernameError.value = '用户名需为4到20位字母、数字或下划线';
    return;
  }
  submittingUsername.value = true;
  try {
    const result = await updateUsername({ username });
    user.value = result.data;
    authStore.setUser(result.data);
    showUsernameDialog.value = false;
  } catch (error: any) {
    usernameError.value = error?.message || '用户名保存失败';
  } finally {
    submittingUsername.value = false;
  }
}

async function sendEmailCode() {
  emailError.value = '';
  emailSuccess.value = '';
  if (!validateEmailForm()) {
    return;
  }
  sendingEmailCode.value = true;
  try {
    await sendBindEmailCode({ email: emailForm.value.email });
    startEmailCountdown();
    emailSuccess.value = '邮箱验证码已发送';
  } catch (error: any) {
    emailError.value = error?.message || '验证码发送失败';
  } finally {
    sendingEmailCode.value = false;
  }
}

async function submitEmail() {
  emailError.value = '';
  emailSuccess.value = '';
  if (!validateEmailForm()) {
    return;
  }
  if (!emailForm.value.emailCode) {
    emailError.value = '请输入邮箱验证码';
    return;
  }
  submittingEmail.value = true;
  try {
    const hadEmail = Boolean(user.value?.email);
    const result = await bindEmail(emailForm.value);
    user.value = result.data;
    authStore.setUser(result.data);
    showEmailDialog.value = false;
    emailSuccess.value = hadEmail ? '邮箱已更新' : '邮箱已绑定';
  } catch (error: any) {
    emailError.value = error?.message || '邮箱保存失败';
  } finally {
    submittingEmail.value = false;
  }
}

async function sendMobileCode() {
  mobileError.value = '';
  mobileSuccess.value = '';
  if (!validateMobileForm()) {
    return;
  }
  if (!validateMobileCaptcha()) {
    return;
  }
  sendingMobileCode.value = true;
  try {
    await sendBindMobileCode({
      mobile: mobileForm.value.mobile,
      captchaId: captcha.value.captchaId,
      captchaCode: mobileForm.value.captchaCode
    });
    startMobileCountdown();
    mobileSuccess.value = '短信验证码已发送';
  } catch (error: any) {
    mobileError.value = error?.message || '验证码发送失败';
    await loadCaptcha();
  } finally {
    sendingMobileCode.value = false;
  }
}

async function submitMobile() {
  mobileError.value = '';
  mobileSuccess.value = '';
  if (!validateMobileForm()) {
    return;
  }
  if (!validateMobileCaptcha()) {
    return;
  }
  if (!mobileForm.value.smsCode) {
    mobileError.value = '请输入短信验证码';
    return;
  }
  submittingMobile.value = true;
  try {
    const result = await bindMobile({
      mobile: mobileForm.value.mobile,
      smsCode: mobileForm.value.smsCode,
      captchaId: captcha.value.captchaId,
      captchaCode: mobileForm.value.captchaCode
    });
    user.value = result.data;
    authStore.setUser(result.data);
    showMobileDialog.value = false;
  } catch (error: any) {
    mobileError.value = error?.message || '手机号保存失败';
  } finally {
    submittingMobile.value = false;
  }
}

async function submitAlipay() {
  alipayError.value = '';
  alipaySuccess.value = '';
  if (!alipayForm.value.realName) {
    alipayError.value = '请输入收款姓名';
    return;
  }
  if (!alipayForm.value.account) {
    alipayError.value = '请输入支付宝账号';
    return;
  }
  submittingAlipay.value = true;
  try {
    const result = await updateAlipayAccount(alipayForm.value);
    user.value = result.data;
    authStore.setUser(result.data);
    alipaySuccess.value = '支付宝收款账户已保存';
    showAlipayDialog.value = false;
  } catch (error: any) {
    alipayError.value = error?.message || '收款账户保存失败';
  } finally {
    submittingAlipay.value = false;
  }
}

async function loadCaptcha() {
  captchaLoading.value = true;
  try {
    const result = await getCaptcha();
    captcha.value = result.data;
    unbindForm.value.captchaCode = '';
  } catch {
    captcha.value = { captchaId: '', imageBase64: '' };
  } finally {
    captchaLoading.value = false;
  }
}

async function sendUnbindCode() {
  unbindError.value = '';
  unbindSuccess.value = '';
  if (!validateUnbindCaptcha()) {
    return;
  }
  sendingUnbindCode.value = true;
  try {
    await sendUnbindEmailCode({
      captchaId: captcha.value.captchaId,
      captchaCode: unbindForm.value.captchaCode
    });
    startUnbindCountdown();
    unbindSuccess.value = '邮箱验证码已发送';
    await loadCaptcha();
  } catch (error: any) {
    unbindError.value = error?.message || '验证码发送失败';
    await loadCaptcha();
  } finally {
    sendingUnbindCode.value = false;
  }
}

async function submitUnbindEmail() {
  unbindError.value = '';
  unbindSuccess.value = '';
  if (!validateUnbindCaptcha()) {
    return;
  }
  if (!unbindForm.value.emailCode) {
    unbindError.value = '请输入邮箱验证码';
    return;
  }
  submittingUnbind.value = true;
  try {
    const result = await unbindEmail({
      emailCode: unbindForm.value.emailCode,
      captchaId: captcha.value.captchaId,
      captchaCode: unbindForm.value.captchaCode
    });
    user.value = result.data;
    authStore.setUser(result.data);
    showUnbindEmailDialog.value = false;
  } catch (error: any) {
    unbindError.value = error?.message || '解绑失败';
    await loadCaptcha();
  } finally {
    submittingUnbind.value = false;
  }
}

function validateUnbindCaptcha() {
  if (!captcha.value.captchaId) {
    unbindError.value = '请先获取图形验证码';
    return false;
  }
  if (!unbindForm.value.captchaCode) {
    unbindError.value = '请输入图形验证码';
    return false;
  }
  return true;
}

function validateMobileCaptcha() {
  if (!captcha.value.captchaId) {
    mobileError.value = '请先获取图形验证码';
    return false;
  }
  if (!mobileForm.value.captchaCode) {
    mobileError.value = '请输入图形验证码';
    return false;
  }
  return true;
}

function validateEmailForm() {
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailForm.value.email)) {
    emailError.value = '请输入正确的邮箱';
    return false;
  }
  if (emailForm.value.email === user.value?.email) {
    emailError.value = '新邮箱不能与当前邮箱相同';
    return false;
  }
  return true;
}

function validateMobileForm() {
  if (!/^1[3-9]\d{9}$/.test(mobileForm.value.mobile)) {
    mobileError.value = '请输入正确的手机号';
    return false;
  }
  if (mobileForm.value.mobile === user.value?.mobile) {
    mobileError.value = '新手机号不能与当前手机号相同';
    return false;
  }
  return true;
}

function startEmailCountdown() {
  emailCountdown.value = 60;
  window.clearInterval(emailCountdownTimer);
  emailCountdownTimer = window.setInterval(() => {
    emailCountdown.value -= 1;
    if (emailCountdown.value <= 0) {
      window.clearInterval(emailCountdownTimer);
    }
  }, 1000);
}

function startMobileCountdown() {
  mobileCountdown.value = 60;
  window.clearInterval(mobileCountdownTimer);
  mobileCountdownTimer = window.setInterval(() => {
    mobileCountdown.value -= 1;
    if (mobileCountdown.value <= 0) {
      window.clearInterval(mobileCountdownTimer);
    }
  }, 1000);
}

function startUnbindCountdown() {
  unbindCountdown.value = 60;
  window.clearInterval(unbindCountdownTimer);
  unbindCountdownTimer = window.setInterval(() => {
    unbindCountdown.value -= 1;
    if (unbindCountdown.value <= 0) {
      window.clearInterval(unbindCountdownTimer);
    }
  }, 1000);
}

function logout() {
  authStore.clearToken();
  user.value = null;
  router.push('/login');
}

function maskAccount(value: string) {
  if (value.length <= 6) {
    return value;
  }
  return `${value.slice(0, 3)}****${value.slice(-3)}`;
}
</script>

<style scoped>
.settings-page {
  min-height: 100vh;
  overflow-x: hidden;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) -82px;
  background: var(--app-bg);
  color: var(--app-text);
}

.settings-content {
  display: grid;
  gap: clamp(16px, 5vw, 22px);
  padding: clamp(18px, 6vw, 24px) clamp(10px, 3.5vw, 12px);
}

.profile-card,
.simple-panel,
.logout-button {
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.profile-card {
  padding: clamp(24px, 8vw, 32px) clamp(10px, 3.5vw, 12px) 0;
}

.avatar {
  display: grid;
  position: relative;
  width: clamp(84px, 25vw, 98px);
  height: clamp(84px, 25vw, 98px);
  place-items: center;
  overflow: hidden;
  margin: 0 auto 30px;
  border: 0;
  border-radius: 50%;
  background: #707070;
  cursor: pointer;
  padding: 0;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar.has-avatar {
  background: transparent;
}

.avatar input {
  display: none;
}

.avatar span {
  position: relative;
  width: 62px;
  height: 62px;
}

.avatar span::before {
  position: absolute;
  top: 2px;
  left: 19px;
  width: 25px;
  height: 27px;
  border-radius: 50%;
  background: #bbb;
  content: "";
}

.avatar span::after {
  position: absolute;
  right: 2px;
  bottom: 0;
  left: 2px;
  height: 32px;
  border-radius: 28px 28px 12px 12px;
  background: #bbb;
  content: "";
}

.avatar-message {
  margin: -18px 0 18px;
  color: var(--app-text-muted);
  font-size: 13px;
  text-align: center;
}

.info-row,
.simple-panel button {
  display: grid;
  width: 100%;
  min-height: clamp(54px, 16vw, 60px);
  grid-template-columns: auto minmax(0, 1fr) 17px;
  align-items: center;
  gap: clamp(8px, 3vw, 12px);
  border: 0;
  border-top: 1px solid var(--app-border);
  padding: 0 12px;
  background: transparent;
  color: var(--app-text);
  text-align: left;
  outline: none;
  -webkit-tap-highlight-color: transparent;
}

.info-row:hover,
.info-row:active,
.info-row:focus,
.info-row:focus-visible,
.simple-panel button:hover,
.simple-panel button:active,
.simple-panel button:focus,
.simple-panel button:focus-visible,
.avatar:hover,
.avatar:active,
.avatar:focus,
.avatar:focus-visible {
  background: transparent;
  outline: none;
  box-shadow: none;
}

.simple-panel button {
  grid-template-columns: minmax(0, 1fr) 17px;
  min-height: 68px;
  border-top: 0;
  padding: 0 20px;
}

.info-row span,
.simple-panel span {
  font-size: clamp(16px, 4.6vw, 18px);
  font-weight: 500;
}

.info-row strong {
  overflow: hidden;
  color: var(--app-text-muted);
  font-size: clamp(14px, 4.2vw, 17px);
  font-weight: 400;
  text-align: right;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.info-row i,
.simple-panel i {
  width: 12px;
  height: 12px;
  border-top: 3px solid var(--app-text-subtle);
  border-right: 3px solid var(--app-text-subtle);
  transform: rotate(45deg);
}

.static-row {
  grid-template-columns: auto minmax(0, 1fr);
}

.static-row i {
  display: none;
}

.logout-button {
  min-height: 56px;
  border: 0;
  color: var(--app-danger);
  font-size: 19px;
  letter-spacing: 0;
}

.dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: grid;
  place-items: center;
  padding: 18px;
  background: rgba(0, 0, 0, 0.62);
}

.password-dialog {
  display: grid;
  width: min(100%, 360px);
  max-height: calc(100vh - 36px);
  overflow-y: auto;
  gap: 14px;
  border-radius: 8px;
  padding: 22px;
  background: var(--app-surface);
}

.password-dialog h2 {
  margin: 0 0 6px;
  font-size: 21px;
  font-weight: 500;
}

.password-dialog input {
  height: 48px;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  padding: 0 14px;
  background: var(--app-surface-soft);
  color: var(--app-text);
  outline: 0;
}

.code-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) clamp(98px, 30vw, 112px);
  gap: 10px;
}

.captcha-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) clamp(104px, 32vw, 120px);
  gap: 10px;
}

.captcha-image {
  display: grid;
  overflow: hidden;
  place-items: center;
}

.captcha-image img {
  display: block;
  width: 100%;
  height: 48px;
  object-fit: cover;
}

.code-row button {
  height: 48px;
  border: 0;
  border-radius: 8px;
  background: var(--app-primary-soft);
  color: var(--app-primary);
}

.password-dialog p {
  margin: 0;
  color: var(--app-danger);
  font-size: 14px;
}

.password-dialog .dialog-success {
  color: var(--app-success);
}

.dialog-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.password-dialog button {
  height: 44px;
  border: 0;
  border-radius: 8px;
  background: var(--app-surface-strong);
  color: var(--app-text);
}

.password-dialog button[type="submit"] {
  background: var(--app-primary);
  color: #fff;
}

.password-dialog .code-row button {
  height: 48px;
  background: var(--app-primary-soft);
  color: var(--app-primary);
}

.password-dialog button:disabled {
  opacity: 0.62;
}

.danger-link {
  width: fit-content;
  justify-self: center;
  border: 0;
  background: transparent;
  color: var(--app-danger);
  font-size: 14px;
}

.password-dialog .danger-link {
  height: auto;
  padding: 0;
  background: transparent;
  color: var(--app-danger);
}
</style>
