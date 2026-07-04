<template>
  <MobileLayout :show-tabbar="false">
    <div class="member-page">
      <main class="member-content">
        <section class="plans-section">
          <h2>{{ isAgentPay ? '选择代理套餐' : '选择套餐' }}</h2>
          <div class="plans-scroll">
            <button
              v-for="item in packages"
              :key="item.id"
              class="plan-card"
              :class="{ selected: selectedPackage?.id === item.id }"
              type="button"
              @click="selectPackage(item)"
            >
              <span v-if="item.badgeText" class="plan-badge">{{ item.badgeText }}</span>
              <span v-if="rightBadgeText(item)" class="plan-badge right">{{ rightBadgeText(item) }}</span>
              <strong>{{ item.name }}</strong>
              <span class="price"><em>￥</em>{{ formatPrice(item.price) }}</span>
              <del v-if="item.originalPrice">原价 ￥{{ formatPrice(item.originalPrice) }}</del>
              <small>{{ benefitText(item) }}</small>
            </button>

            <div v-if="!loading && packages.length === 0" class="empty-plan">
              暂无可用{{ isAgentPay ? '代理' : '会员' }}套餐
            </div>
          </div>
        </section>

        <section class="panel payment-panel">
          <h2>支付方式</h2>
          <button
            v-for="item in visiblePayMethods"
            :key="item.code"
            class="pay-row"
            :class="{ selected: selectedPay === item.code }"
            type="button"
            @click="selectedPay = item.code"
          >
            <span class="pay-logo" :class="{ [item.code]: true, image: !!payIcon(item.code) }" aria-hidden="true">
              <img :src="payIcon(item.code)" alt="" />
            </span>
            <span>{{ item.name }}</span>
            <span class="pay-check" aria-hidden="true"></span>
          </button>
          <p v-if="!visiblePayMethods.length" class="payment-empty">暂无可用支付方式</p>
        </section>

        <section class="panel notice-panel">
          <h2>购买须知</h2>
          <p>{{ isAgentPay ? '请您仔细阅读以下说明内容，用户开通代理权益即视为您已阅读并同意说明内容' : '请您仔细阅读以下说明内容，用户购买会员权益即视为您已阅读并同意说明内容' }}</p>
          <ol>
            <li v-for="item in noticeItems" :key="item">{{ item }}</li>
          </ol>
        </section>

      </main>

      <footer class="checkout-bar">
        <p v-if="paymentError" class="payment-error">{{ paymentError }}</p>
        <button class="pay-button" type="button" :disabled="!selectedPackage || !selectedPay || paying" @click="payNow">
          {{ paying ? '创建订单中' : '立即支付' }}
          <span v-if="selectedPackage">￥{{ formatPrice(selectedPackage.price) }}</span>
        </button>
        <p>
          开通即表示同意
          <RouterLink to="/terms">《服务协议》</RouterLink>
          <RouterLink to="/privacy">《隐私协议》</RouterLink>
          <RouterLink to="/payment-agreement">《支付协议》</RouterLink>
        </p>
      </footer>

      <div v-if="successDialogVisible" class="payment-success-mask" role="dialog" aria-modal="true">
        <section class="payment-success-dialog">
          <div class="payment-success-icon" aria-hidden="true"></div>
          <h2>{{ successTitle }}</h2>
          <p>{{ successMessage }}</p>
          <div class="payment-success-actions">
            <button class="success-secondary" type="button" @click="closeSuccessDialog">知道了</button>
            <button class="success-primary" type="button" @click="goAfterPayment">去使用</button>
          </div>
        </section>
      </div>
    </div>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { RouterLink, useRoute, useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getAgentPackages, getMemberPackages, type MemberPackage } from '@/api/member';
import { createPaymentOrder, getPaymentConfig, getPaymentOrderStatus, syncPaymentOrderStatus, type PaymentConfig, type PaymentOrderStatus } from '@/api/payment';
import { getUiIconConfig, type UiIconConfig } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const route = useRoute();
const router = useRouter();
const appCache = useAppCacheStore();
const packages = ref<MemberPackage[]>([]);
const selectedId = ref<number | null>(null);
const loading = ref(false);
const selectedPay = ref('');
const paying = ref(false);
const paymentError = ref('');
const successDialogVisible = ref(false);
const paidOrder = ref<PaymentOrderStatus | null>(null);
let paymentPollTimer: number | undefined;
let paymentPollCount = 0;
const PENDING_PAYMENT_KEY = 'yunxi_pending_payment_order';
const DEFAULT_PAYMENT_ICONS: Record<string, string> = {
  wechat: '/icons/wechat-pay.png',
  alipay: '/icons/alipay.png'
};
const paymentIcons = ref<Record<string, string>>({
  ...DEFAULT_PAYMENT_ICONS
});
const paymentConfig = ref<PaymentConfig>({
  wechatH5Enabled: 0,
  alipayH5Enabled: 0
});

const payMethods = [
  { code: 'wechat', name: '微信支付' },
  { code: 'alipay', name: '支付宝' }
];

const isAgentPay = computed(() => route.path.includes('/agent'));
const selectedPackage = computed(() => packages.value.find((item) => item.id === selectedId.value) || null);
const visiblePayMethods = computed(() => payMethods.filter((item) => {
  if (item.code === 'wechat') {
    return paymentConfig.value.wechatH5Enabled === 1;
  }
  return paymentConfig.value.alipayH5Enabled === 1;
}));
const successTitle = computed(() => paidOrder.value?.packageType === 'AGENT' ? '代理已开通' : '会员已开通');
const successMessage = computed(() => {
  const name = paidOrder.value?.packageName || (paidOrder.value?.packageType === 'AGENT' ? '代理套餐' : '会员套餐');
  return `${name} 已开通成功，权益已同步到当前账号。`;
});
const noticeItems = computed(() => {
  if (isAgentPay.value) {
    return [
      '代理服务开通后即时生效，权益以所选代理套餐说明为准',
      '代理权益为虚拟服务，购买后不支持退款，请谨慎购买',
      '推广期间必须遵守国家相关法律法规及平台规则',
      '必须以真实产品情况进行推广，不能夸大宣传或虚假承诺',
      '请不要触碰平台红线，否则可能会导致奖励无法正常发放',
      '扣款成功权益未生效，请等待10分钟或联系客服',
      '如有疑问请联系客服'
    ];
  }
  return [
    '服务开通后即时生效，有效期自开通之日起计算',
    '会员权益为虚拟服务，购买后不支持退款，请谨慎购买',
    '开通会员后可支持按需升级，如购买低配套餐后升级高级套餐',
    'VIP权益仅限当前账号使用，不可转让',
    '在法律允许范围内，本公司对本产品享有最终解释权',
    '扣款成功权益未生效，请等待10分钟或联系客服',
    '禁止夸大宣传、虚假承诺，代理推广期间须遵守相关法律法规',
    '请不要触碰平台红线，否则可能会导致佣金无法正常发放',
    '如有疑问请联系客服'
  ];
});

onMounted(() => {
  appCache.hydrate();
  applyCachedMemberPage();
  loadPackages();
  loadPaymentConfig();
  loadPaymentIcons();
  checkPendingPayment();
});

onBeforeUnmount(() => {
  stopPaymentPolling();
});

async function loadPackages() {
  loading.value = true;
  try {
    const result = isAgentPay.value ? await getAgentPackages() : await getMemberPackages();
    packages.value = result.data;
    appCache.set(isAgentPay.value ? 'agent-packages' : 'member-packages', result.data);
    const queryPackageId = Number(route.query.packageId);
    selectedId.value = result.data.some((item) => item.id === queryPackageId)
      ? queryPackageId
      : result.data[0]?.id ?? null;
  } finally {
    loading.value = false;
  }
}

function selectPackage(item: MemberPackage) {
  selectedId.value = item.id;
}

function formatPrice(value: number) {
  const numeric = Number(value);
  return Number.isInteger(numeric) ? String(numeric) : numeric.toFixed(1);
}

function benefitText(item: MemberPackage) {
  const giftText = isAgentPay.value && item.giftMemberDays != null
    ? `；${item.giftMemberDays <= 0 ? '赠送永久会员' : `赠送${item.giftMemberDays}天会员`}`
    : '';
  const commissionText = isAgentPay.value && item.commissionRate != null && Number(item.commissionRate) > 0
    ? `；下级会员消费${formatRate(item.commissionRate)}%奖励`
    : '';
  if (item.description) {
    const description = isAgentPay.value
      ? item.description
        .split(/[；;。]/)
        .map((text) => text.trim())
        .filter((text) => text && !isGiftMemberText(text) && !isCommissionText(text))
        .join('；')
      : item.description;
    return `${description}${giftText}${commissionText}`;
  }
  if (isAgentPay.value) {
    return `${item.validDays <= 0 ? '永久代理权益' : `${item.validDays}天代理权益`}${giftText}${commissionText}`;
  }
  return item.validDays <= 0 ? '永久会员权益' : `${item.validDays}天会员权益`;
}

function isGiftMemberText(text: string) {
  return /赠送.*会员|会员.*赠送/.test(text);
}

function isCommissionText(text: string) {
  return /奖励|分成|佣金/.test(text);
}

function formatRate(value: number | string) {
  const rate = Number(value);
  if (!Number.isFinite(rate)) {
    return '0';
  }
  return rate % 1 === 0 ? String(rate) : rate.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}

function rightBadgeText(item: MemberPackage) {
  if (item.rightBadgeText) {
    return item.rightBadgeText;
  }
  if (isAgentPay.value && item.commissionRate != null && Number(item.commissionRate) > 0) {
    return `返${formatRate(item.commissionRate)}%`;
  }
  return '';
}

function payIcon(code: string) {
  return paymentIcons.value[code] || DEFAULT_PAYMENT_ICONS[code] || '';
}

async function loadPaymentConfig() {
  try {
    const result = await getPaymentConfig();
    applyPaymentConfig(result.data);
    appCache.set('payment-config', result.data);
  } catch {
    normalizeSelectedPay();
  }
}

function applyPaymentConfig(config: PaymentConfig) {
  paymentConfig.value = {
    wechatH5Enabled: config.wechatH5Enabled === 1 ? 1 : 0,
    alipayH5Enabled: config.alipayH5Enabled === 1 ? 1 : 0
  };
  normalizeSelectedPay();
}

function normalizeSelectedPay() {
  if (visiblePayMethods.value.some((item) => item.code === selectedPay.value)) {
    return;
  }
  selectedPay.value = visiblePayMethods.value[0]?.code || '';
}

async function loadPaymentIcons() {
  try {
    const result = await getUiIconConfig();
    paymentIcons.value.wechat = result.data.wechatPayIcon || DEFAULT_PAYMENT_ICONS.wechat;
    paymentIcons.value.alipay = result.data.alipayIcon || DEFAULT_PAYMENT_ICONS.alipay;
    appCache.set('ui-icons', result.data);
  } catch {
    if (!paymentIcons.value.wechat || !paymentIcons.value.alipay) {
      paymentIcons.value = { ...DEFAULT_PAYMENT_ICONS };
    }
  }
}

function applyCachedMemberPage() {
  const cachedPackages = appCache.get<MemberPackage[]>(isAgentPay.value ? 'agent-packages' : 'member-packages');
  if (cachedPackages?.length) {
    packages.value = cachedPackages;
    const queryPackageId = Number(route.query.packageId);
    selectedId.value = cachedPackages.some((item) => item.id === queryPackageId)
      ? queryPackageId
      : cachedPackages[0]?.id ?? null;
  }
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  if (cachedIcons) {
    paymentIcons.value.wechat = cachedIcons.wechatPayIcon || DEFAULT_PAYMENT_ICONS.wechat;
    paymentIcons.value.alipay = cachedIcons.alipayIcon || DEFAULT_PAYMENT_ICONS.alipay;
  }
  const cachedPaymentConfig = appCache.get<PaymentConfig>('payment-config');
  if (cachedPaymentConfig) {
    applyPaymentConfig(cachedPaymentConfig);
  }
}

async function payNow() {
  if (!selectedPackage.value || !selectedPay.value) {
    paymentError.value = !selectedPay.value ? '暂无可用支付方式，请联系管理员' : '';
    return;
  }
  paying.value = true;
  paymentError.value = '';
  try {
    const result = await createPaymentOrder({
      packageId: selectedPackage.value.id,
      packageType: isAgentPay.value ? 'AGENT' : 'MEMBER',
      payMethod: selectedPay.value === 'wechat' ? 'WECHAT' : 'ALIPAY',
      returnUrl: buildPaymentReturnUrl(resultOrderReturnType())
    });
    if (result.data.payUrl) {
      rememberPendingPayment(result.data.orderNo, result.data.payMethod);
      window.location.href = result.data.payUrl;
      return;
    }
    paymentError.value = '支付链接创建失败，请稍后再试';
  } catch (error: any) {
    paymentError.value = error?.message || '支付订单创建失败';
  } finally {
    paying.value = false;
  }
}

function rememberPendingPayment(orderNo: string, payMethod: string) {
  paymentPollCount = 0;
  stopPaymentPolling();
  localStorage.setItem(PENDING_PAYMENT_KEY, JSON.stringify({
    orderNo,
    payMethod,
    packageType: isAgentPay.value ? 'AGENT' : 'MEMBER',
    createdAt: Date.now()
  }));
}

function readPendingPayment(): { orderNo: string; packageType?: string; createdAt?: number } | null {
  const raw = localStorage.getItem(PENDING_PAYMENT_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw);
  } catch {
    localStorage.removeItem(PENDING_PAYMENT_KEY);
    return null;
  }
}

async function checkPendingPayment() {
  const queryOrderNo = typeof route.query.orderNo === 'string' ? route.query.orderNo : '';
  const queryPaymentType = typeof route.query.paymentType === 'string' ? route.query.paymentType : '';
  if (queryOrderNo && (!queryPaymentType || queryPaymentType === resultOrderReturnType())) {
    await refreshPaymentStatus(queryOrderNo);
    return;
  }
  const pending = readPendingPayment();
  if (!pending?.orderNo) {
    return;
  }
  if (pending.packageType && pending.packageType !== (isAgentPay.value ? 'AGENT' : 'MEMBER')) {
    return;
  }
  await refreshPaymentStatus(pending.orderNo);
}

async function refreshPaymentStatus(orderNo: string) {
  try {
    const result = paymentPollCount <= 3
      ? await syncPaymentOrderStatus(orderNo)
      : await getPaymentOrderStatus(orderNo);
    if (result.data.status === 'PAID') {
      paidOrder.value = result.data;
      successDialogVisible.value = true;
      localStorage.removeItem(PENDING_PAYMENT_KEY);
      stopPaymentPolling();
      return;
    }
    startPaymentPolling(orderNo);
  } catch {
    stopPaymentPolling();
  }
}

function startPaymentPolling(orderNo: string) {
  if (paymentPollTimer || paymentPollCount >= 8) {
    return;
  }
  paymentPollTimer = window.setInterval(async () => {
    paymentPollCount += 1;
    if (paymentPollCount > 8) {
      stopPaymentPolling();
      return;
    }
    await refreshPaymentStatus(orderNo);
  }, 2000);
}

function resultOrderReturnType() {
  return isAgentPay.value ? 'agent' : 'member';
}

function buildPaymentReturnUrl(type: string) {
  const url = new URL(window.location.href);
  url.searchParams.set('paymentReturn', '1');
  url.searchParams.set('paymentType', type);
  return url.toString();
}

function stopPaymentPolling() {
  if (paymentPollTimer) {
    window.clearInterval(paymentPollTimer);
    paymentPollTimer = undefined;
  }
}

function closeSuccessDialog() {
  successDialogVisible.value = false;
}

function goAfterPayment() {
  successDialogVisible.value = false;
  router.replace('/profile');
}
</script>

<style scoped>
.member-page {
  min-height: 100vh;
  overflow-x: hidden;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) -82px;
  padding-bottom: calc(164px + env(safe-area-inset-bottom));
  background: var(--app-bg);
  color: var(--app-text);
}

.member-content {
  display: grid;
  gap: clamp(14px, 4vw, 18px);
  padding: clamp(22px, 7vw, 28px) clamp(12px, 4vw, 16px) 0;
}

h2 {
  margin: 0;
  font-size: clamp(20px, 5.8vw, 22px);
  font-weight: 500;
  letter-spacing: 0;
}

.plans-section {
  display: grid;
  gap: clamp(14px, 4vw, 18px);
}

.plans-scroll {
  display: grid;
  grid-auto-columns: minmax(clamp(142px, 42vw, 168px), 1fr);
  grid-auto-flow: column;
  gap: 12px;
  overflow-x: auto;
  padding-bottom: 4px;
  scrollbar-width: none;
}

.plans-scroll::-webkit-scrollbar {
  display: none;
}

.plan-card {
  position: relative;
  container-type: inline-size;
  display: grid;
  min-height: 128px;
  align-content: center;
  gap: 7px;
  overflow: hidden;
  border: 1px solid transparent;
  border-radius: 8px;
  padding: 32px 12px 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  color: var(--app-text);
  text-align: center;
}

.plan-card.selected {
  border-color: var(--app-primary);
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--app-primary) 38%, transparent) inset;
}

.plan-card strong {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  font-size: clamp(16px, 11cqw, 22px);
  font-weight: 500;
  line-height: 1.2;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.price {
  color: var(--app-danger);
  font-size: clamp(25px, 18cqw, 38px);
  line-height: 1;
}

.price em {
  margin-right: clamp(4px, 3cqw, 8px);
  font-size: clamp(13px, 8cqw, 18px);
  font-style: normal;
}

.plan-card del {
  color: var(--app-text-subtle);
  font-size: clamp(12px, 7cqw, 15px);
  line-height: 1.25;
}

.plan-card small {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  color: var(--app-text-muted);
  font-size: clamp(11px, 6cqw, 13px);
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.plan-badge {
  position: absolute;
  top: 0;
  left: 0;
  display: inline-flex;
  width: max-content;
  max-width: calc(100% - 14px);
  min-width: 0;
  align-items: center;
  justify-content: center;
  padding: clamp(5px, 4cqw, 8px) clamp(12px, 8cqw, 22px);
  background: linear-gradient(90deg, #ff6f77, #ffa06a);
  color: #fff3ef;
  font-size: clamp(11px, 5cqw, 13px);
  line-height: 1.2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.plan-badge.right {
  right: 0;
  left: auto;
  background: linear-gradient(90deg, #5b67d8, #7c54bc);
  color: #f7f4ff;
}

.empty-plan {
  display: grid;
  min-height: 128px;
  place-items: center;
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text-muted);
}

.panel {
  display: grid;
  gap: clamp(14px, 4vw, 18px);
  border-radius: 8px;
  padding: clamp(17px, 5vw, 21px) clamp(14px, 4.5vw, 18px);
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.payment-panel {
  gap: 14px;
}

.pay-row {
  position: relative;
  display: grid;
  min-height: clamp(64px, 19vw, 72px);
  grid-template-columns: clamp(40px, 12vw, 46px) minmax(0, 1fr);
  align-items: center;
  gap: clamp(11px, 4vw, 16px);
  border: 1px solid transparent;
  border-radius: 8px;
  padding: 0 clamp(48px, 13vw, 54px) 0 clamp(13px, 4vw, 16px);
  background: var(--app-surface-soft);
  color: var(--app-text);
  text-align: left;
  transition: border-color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;
}

.pay-row.selected {
  border-color: var(--app-primary);
  background: var(--app-primary-soft);
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--app-primary) 18%, transparent) inset;
}

.pay-logo {
  display: grid;
  width: clamp(34px, 10vw, 38px);
  height: clamp(34px, 10vw, 38px);
  place-items: center;
  border-radius: 50%;
  background: var(--app-surface);
  color: #fff;
  font-weight: 700;
}

.pay-logo.wechat {
  color: var(--app-success);
}

.pay-logo.alipay {
  color: var(--app-primary);
}

.pay-logo.image {
  overflow: hidden;
  background: transparent;
  color: inherit;
}

.pay-logo img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.pay-check {
  position: absolute;
  top: 50%;
  right: 18px;
  width: 20px;
  height: 20px;
  border: 1.5px solid var(--app-border);
  border-radius: 50%;
  background: var(--app-surface);
  transform: translateY(-50%);
  transition: border-color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;
}

.selected .pay-check {
  border-color: var(--app-primary);
  background: var(--app-primary);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--app-primary) 14%, transparent);
}

.selected .pay-check::after {
  position: absolute;
  top: 5px;
  left: 5px;
  width: 8px;
  height: 4px;
  border-bottom: 2px solid #fff;
  border-left: 2px solid #fff;
  content: "";
  transform: rotate(-45deg);
}

.notice-panel {
  color: var(--app-text-muted);
  line-height: 1.8;
}

.notice-panel p,
.notice-panel ol {
  margin: 0;
}

.notice-panel p {
  color: var(--app-text);
  font-size: 16px;
}

.notice-panel ol {
  display: grid;
  gap: 8px;
  padding-left: 19px;
  font-size: 14px;
}

.checkout-bar {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 15;
  padding: clamp(10px, 3.5vw, 14px) clamp(12px, 4vw, 16px) calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--app-border);
  background: color-mix(in srgb, var(--app-surface) 95%, transparent);
  backdrop-filter: blur(14px);
}

.pay-button {
  width: 100%;
  height: clamp(50px, 14vw, 56px);
  border: 0;
  border-radius: 7px;
  background: var(--app-primary);
  color: #fff;
  font-size: clamp(17px, 5vw, 20px);
}

.payment-error {
  margin: 0 0 10px;
  color: var(--app-danger);
  font-size: 14px;
  text-align: center;
}

.payment-empty {
  margin: 0;
  color: var(--app-text-muted);
  font-size: 14px;
  text-align: center;
}

.pay-button span {
  margin-left: 14px;
}

.pay-button:disabled {
  opacity: 0.62;
}

.checkout-bar p {
  margin: 12px 0 0;
  color: var(--app-text-muted);
  font-size: 13px;
  text-align: center;
}

.checkout-bar a {
  color: var(--app-primary);
  text-decoration: none;
}

.payment-success-mask {
  position: fixed;
  inset: 0;
  z-index: 40;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(8, 18, 36, 0.42);
  backdrop-filter: blur(10px);
}

.payment-success-dialog {
  display: grid;
  width: min(100%, 326px);
  justify-items: center;
  gap: 14px;
  border-radius: 8px;
  padding: 28px 22px 22px;
  background: var(--app-surface);
  box-shadow: 0 18px 46px rgba(8, 18, 36, 0.2);
  color: var(--app-text);
  text-align: center;
}

.payment-success-icon {
  position: relative;
  width: 58px;
  height: 58px;
  border-radius: 50%;
  background: var(--app-success);
  box-shadow: 0 10px 24px color-mix(in srgb, var(--app-success) 28%, transparent);
}

.payment-success-icon::after {
  position: absolute;
  top: 18px;
  left: 16px;
  width: 26px;
  height: 14px;
  border-bottom: 4px solid #fff;
  border-left: 4px solid #fff;
  content: "";
  transform: rotate(-45deg);
}

.payment-success-dialog h2,
.payment-success-dialog p {
  margin: 0;
}

.payment-success-dialog h2 {
  font-size: 22px;
  font-weight: 600;
}

.payment-success-dialog p {
  color: var(--app-text-muted);
  font-size: 15px;
  line-height: 1.6;
}

.payment-success-actions {
  display: grid;
  width: 100%;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 6px;
}

.payment-success-actions button {
  height: 44px;
  border-radius: 8px;
  font-size: 16px;
}

.success-secondary {
  border: 1px solid var(--app-border);
  background: var(--app-surface);
  color: var(--app-text);
}

.success-primary {
  border: 0;
  background: var(--app-primary);
  color: #fff;
}

@media (max-width: 360px) {
  .plans-scroll {
    grid-auto-columns: minmax(136px, 1fr);
  }

  .price {
    font-size: 28px;
  }

  .pay-row {
    min-height: 66px;
  }
}
</style>
