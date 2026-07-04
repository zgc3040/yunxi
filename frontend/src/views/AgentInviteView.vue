<template>
  <MobileLayout :show-tabbar="false">
    <section class="invite-page">
      <header class="invite-header">
        <button type="button" aria-label="返回" @click="router.back()">
          <span></span>
        </button>
        <h1>邀请海报</h1>
      </header>

      <section class="poster">
        <div class="poster-top">
          <span>云羲AI</span>
          <strong>邀请你一起开通会员</strong>
          <p>通过我的专属链接注册并开通会员，即可开始使用平台会员权益。</p>
        </div>

        <div class="qr-box">
          <img v-if="qrUrl" :src="qrUrl" alt="邀请二维码" />
          <span v-else>加载中</span>
        </div>

        <div class="invite-code">
          <span>邀请码</span>
          <strong>{{ inviteCode || '--' }}</strong>
          <button class="save-poster-button" type="button" :disabled="!inviteLink || savingPoster" @click="saveInvitePoster">
            {{ saveButtonText }}
          </button>
        </div>
      </section>

      <section class="link-card">
        <span>邀请链接</span>
        <p>{{ inviteLink || '正在生成邀请链接' }}</p>
        <button type="button" :disabled="!inviteLink" @click="copyInviteLink">
          {{ copied ? '复制成功' : '复制链接' }}
        </button>
      </section>

      <p v-if="errorMessage" class="invite-error">{{ errorMessage }}</p>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import QRCode from 'qrcode';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getAgentInvite } from '@/api/user';

const router = useRouter();
const inviteCode = ref('');
const errorMessage = ref('');
const copied = ref(false);
const qrUrl = ref('');
const savingPoster = ref(false);
const saveStatus = ref<'idle' | 'saved' | 'failed'>('idle');
let saveStatusTimer: number | undefined;

const inviteLink = computed(() => {
  if (!inviteCode.value) {
    return '';
  }
  return `${window.location.origin}/register?invite=${encodeURIComponent(inviteCode.value)}`;
});
const saveButtonText = computed(() => {
  if (savingPoster.value) {
    return '正在生成';
  }
  if (saveStatus.value === 'saved') {
    return '已保存';
  }
  if (saveStatus.value === 'failed') {
    return '保存失败';
  }
  return '保存邀请卡片';
});

onMounted(() => {
  loadInvite();
});

watch(inviteLink, (link) => {
  generateQr(link);
}, { immediate: true });

async function loadInvite() {
  errorMessage.value = '';
  try {
    const result = await getAgentInvite();
    inviteCode.value = result.data.inviteCode;
  } catch (error: any) {
    errorMessage.value = error?.message || '邀请信息加载失败';
  }
}

async function copyInviteLink() {
  if (!inviteLink.value) {
    return;
  }
  try {
    await navigator.clipboard.writeText(inviteLink.value);
    copied.value = true;
  } catch {
    const input = document.createElement('input');
    input.value = inviteLink.value;
    document.body.appendChild(input);
    input.select();
    document.execCommand('copy');
    document.body.removeChild(input);
    copied.value = true;
  }
  window.setTimeout(() => {
    copied.value = false;
  }, 1600);
}

async function generateQr(link: string) {
  qrUrl.value = '';
  if (!link) {
    return;
  }
  try {
    qrUrl.value = await QRCode.toDataURL(link, {
      width: 440,
      margin: 2,
      color: {
        dark: '#14233a',
        light: '#ffffff'
      }
    });
  } catch {
    errorMessage.value = '邀请二维码生成失败';
  }
}

async function saveInvitePoster() {
  if (!inviteLink.value || !qrUrl.value) {
    showSaveStatus('failed');
    return;
  }
  savingPoster.value = true;
  saveStatus.value = 'idle';
  try {
    const blob = await renderInvitePosterBlob();
    await savePosterBlob(blob, `yunxi-invite-${inviteCode.value || 'poster'}.jpg`);
    showSaveStatus('saved');
  } catch (error: any) {
    if (error?.name !== 'AbortError') {
      showSaveStatus('failed');
    }
  } finally {
    savingPoster.value = false;
  }
}

function showSaveStatus(status: 'saved' | 'failed') {
  saveStatus.value = status;
  if (saveStatusTimer) {
    window.clearTimeout(saveStatusTimer);
  }
  saveStatusTimer = window.setTimeout(() => {
    saveStatus.value = 'idle';
  }, 1400);
}

async function savePosterBlob(blob: Blob, filename: string) {
  const file = new File([blob], filename, { type: 'image/jpeg' });
  const sharePayload = {
    files: [file],
    title: '云羲AI邀请卡片',
    text: '保存云羲AI邀请卡片'
  };
  if (navigator.canShare?.({ files: [file] })) {
    await navigator.share(sharePayload);
    return;
  }
  downloadBlob(blob, filename);
}

function downloadBlob(blob: Blob, filename: string) {
  const imageUrl = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = imageUrl;
  link.download = filename;
  link.rel = 'noopener';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.setTimeout(() => URL.revokeObjectURL(imageUrl), 1200);
}

async function renderInvitePosterBlob() {
  const canvas = document.createElement('canvas');
  const scale = 2;
  const width = 750;
  const height = 1080;
  canvas.width = width * scale;
  canvas.height = height * scale;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('当前浏览器不支持保存邀请卡片');
  }
  ctx.scale(scale, scale);
  drawPosterBackground(ctx, width, height);
  drawPosterCard(ctx, width, height);

  const qrImage = await loadImage(qrUrl.value);
  ctx.drawImage(qrImage, 275, 522, 200, 200);

  ctx.fillStyle = '#8a94a3';
  ctx.font = '28px sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText('邀请码', width / 2, 790);
  ctx.fillStyle = '#14233a';
  ctx.font = 'bold 48px sans-serif';
  ctx.fillText(inviteCode.value || '--', width / 2, 852);
  ctx.fillStyle = '#7c8794';
  ctx.font = '24px sans-serif';
  wrapCanvasText(ctx, '扫码或复制邀请链接注册开通会员', width / 2, 924, 620, 34, 'center');

  return new Promise<Blob>((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (!blob) {
        reject(new Error('邀请卡片保存失败'));
        return;
      }
      resolve(blob);
    }, 'image/jpeg', 0.92);
  });
}

function drawPosterBackground(ctx: CanvasRenderingContext2D, width: number, height: number) {
  const pageGradient = ctx.createLinearGradient(0, 0, 0, height);
  pageGradient.addColorStop(0, '#eaf7ff');
  pageGradient.addColorStop(0.46, '#f7fbf8');
  pageGradient.addColorStop(1, '#ffffff');
  ctx.fillStyle = pageGradient;
  ctx.fillRect(0, 0, width, height);
}

function drawPosterCard(ctx: CanvasRenderingContext2D, width: number, height: number) {
  drawRoundRect(ctx, 54, 60, width - 108, height - 120, 20);
  ctx.fillStyle = '#ffffff';
  ctx.shadowColor = 'rgba(40, 83, 119, 0.16)';
  ctx.shadowBlur = 36;
  ctx.shadowOffsetY = 18;
  ctx.fill();
  ctx.shadowColor = 'transparent';

  ctx.save();
  drawRoundRect(ctx, 54, 60, width - 108, 390, 20);
  ctx.clip();
  const topGradient = ctx.createLinearGradient(54, 60, width - 54, 450);
  topGradient.addColorStop(0, '#2f7cf6');
  topGradient.addColorStop(1, '#2dbab0');
  ctx.fillStyle = topGradient;
  ctx.fillRect(54, 60, width - 108, 390);
  ctx.fillStyle = 'rgba(255, 232, 176, 0.34)';
  ctx.beginPath();
  ctx.arc(90, 112, 58, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = 'rgba(255, 255, 255, 0.16)';
  ctx.beginPath();
  ctx.arc(632, 128, 138, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();

  ctx.fillStyle = 'rgba(255, 255, 255, 0.78)';
  ctx.font = '28px sans-serif';
  ctx.textAlign = 'left';
  ctx.fillText('云羲AI', 108, 136);
  ctx.fillStyle = '#ffffff';
  ctx.font = 'bold 54px sans-serif';
  wrapCanvasText(ctx, '邀请你一起开通会员', 108, 218, 390, 66, 'left');
  ctx.fillStyle = 'rgba(255, 255, 255, 0.84)';
  ctx.font = '28px sans-serif';
  wrapCanvasText(ctx, '通过我的专属链接注册并开通会员，即可开始使用平台会员权益。', 108, 350, 510, 42, 'left');

  drawRoundRect(ctx, 255, 502, 240, 240, 16);
  ctx.fillStyle = '#ffffff';
  ctx.fill();
  ctx.strokeStyle = '#edf1f4';
  ctx.lineWidth = 2;
  ctx.stroke();
}

function drawRoundRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
  radius: number
) {
  ctx.beginPath();
  ctx.moveTo(x + radius, y);
  ctx.lineTo(x + width - radius, y);
  ctx.quadraticCurveTo(x + width, y, x + width, y + radius);
  ctx.lineTo(x + width, y + height - radius);
  ctx.quadraticCurveTo(x + width, y + height, x + width - radius, y + height);
  ctx.lineTo(x + radius, y + height);
  ctx.quadraticCurveTo(x, y + height, x, y + height - radius);
  ctx.lineTo(x, y + radius);
  ctx.quadraticCurveTo(x, y, x + radius, y);
  ctx.closePath();
}

function wrapCanvasText(
  ctx: CanvasRenderingContext2D,
  text: string,
  x: number,
  y: number,
  maxWidth: number,
  lineHeight: number,
  align: CanvasTextAlign
) {
  ctx.textAlign = align;
  let line = '';
  let currentY = y;
  Array.from(text).forEach((char) => {
    const testLine = line + char;
    if (ctx.measureText(testLine).width > maxWidth && line) {
      ctx.fillText(line, x, currentY);
      line = char;
      currentY += lineHeight;
      return;
    }
    line = testLine;
  });
  if (line) {
    ctx.fillText(line, x, currentY);
  }
}

function loadImage(src: string) {
  return new Promise<HTMLImageElement>((resolve, reject) => {
    const image = new Image();
    image.onload = () => resolve(image);
    image.onerror = () => reject(new Error('二维码加载失败'));
    image.src = src;
  });
}
</script>

<style scoped>
.invite-page {
  min-height: 100vh;
  min-height: 100dvh;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) calc(-1 * clamp(24px, 7vw, 36px));
  overflow-x: hidden;
  overflow-y: auto;
  padding: clamp(12px, 4vw, 18px) clamp(14px, 4vw, 18px) calc(clamp(18px, 5vw, 28px) + env(safe-area-inset-bottom));
  background:
    linear-gradient(
      180deg,
      color-mix(in srgb, var(--app-primary) 10%, var(--app-bg)) 0%,
      color-mix(in srgb, var(--app-success) 7%, var(--app-bg)) 42%,
      var(--app-bg) 100%
    );
  color: var(--app-text);
  -webkit-overflow-scrolling: touch;
}

.invite-header {
  display: grid;
  grid-template-columns: 42px 1fr 42px;
  align-items: center;
  min-height: clamp(38px, 10vw, 46px);
}

.invite-header button {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 0;
  background: transparent;
}

.invite-header button span {
  width: 15px;
  height: 15px;
  border-bottom: 2px solid var(--app-text);
  border-left: 2px solid var(--app-text);
  transform: rotate(45deg);
}

.invite-header h1 {
  margin: 0;
  color: var(--app-text);
  font-size: clamp(19px, 5.4vw, 23px);
  font-weight: 600;
  text-align: center;
}

.poster {
  display: grid;
  overflow: visible;
  margin-top: clamp(8px, 2.2vh, 16px);
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.save-poster-button {
  height: auto;
  margin-top: 0;
  border: 0;
  background: transparent;
  color: var(--app-primary);
  font-size: clamp(13px, 3.5vw, 14px);
  font-weight: 500;
}

.save-poster-button:disabled {
  color: var(--app-text-subtle);
}

.poster-top {
  min-height: clamp(164px, 45vw, 220px);
  padding: clamp(22px, 6vw, 32px);
  background:
    radial-gradient(circle at 16% 18%, rgba(255, 232, 176, 0.85), transparent 24%),
    radial-gradient(circle at 86% 20%, rgba(44, 198, 180, 0.45), transparent 28%),
    linear-gradient(135deg, #2f7cf6 0%, #2dbab0 100%);
  color: #fff;
}

.poster-top span {
  color: rgba(255, 255, 255, 0.78);
  font-size: clamp(13px, 3.6vw, 15px);
}

.poster-top strong {
  display: block;
  margin-top: clamp(12px, 3.8vw, 16px);
  max-width: 10em;
  font-size: clamp(24px, 6.8vw, 32px);
  font-weight: 700;
  line-height: 1.24;
}

.poster-top p {
  margin: clamp(10px, 3.5vw, 14px) 0 0;
  max-width: 18em;
  color: rgba(255, 255, 255, 0.82);
  font-size: clamp(13px, 3.6vw, 15px);
  line-height: 1.55;
}

.qr-box {
  display: grid;
  width: clamp(158px, 46vw, 208px);
  height: clamp(158px, 46vw, 208px);
  place-items: center;
  margin: clamp(20px, 6vw, 30px) auto 0;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  background: #fff;
}

.qr-box img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.qr-box span {
  color: var(--app-text-subtle);
}

.invite-code {
  display: grid;
  place-items: center;
  gap: 7px;
  padding: clamp(16px, 5vw, 24px) 16px clamp(18px, 5.4vw, 26px);
}

.invite-code span {
  color: var(--app-text-subtle);
  font-size: 14px;
}

.invite-code strong {
  color: var(--app-text);
  font-size: clamp(20px, 5.8vw, 26px);
  letter-spacing: 2px;
}

.link-card {
  margin-top: clamp(8px, 2.2vh, 16px);
  border-radius: 8px;
  padding: clamp(10px, 2.6vh, 16px);
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.link-card span {
  color: var(--app-text-subtle);
  font-size: 14px;
}

.link-card p {
  display: -webkit-box;
  margin: 6px 0 9px;
  overflow: hidden;
  overflow-wrap: anywhere;
  color: var(--app-text);
  font-size: 14px;
  line-height: 1.35;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.link-card button {
  width: 100%;
  height: clamp(36px, min(10vw, 6vh), 42px);
  border: 0;
  border-radius: 22px;
  background: var(--app-primary);
  color: #fff;
  font-size: 16px;
}

.link-card button:disabled {
  opacity: 0.55;
}

.invite-error {
  margin: 14px 0 0;
  color: var(--app-danger);
  font-size: 14px;
  text-align: center;
}

</style>
