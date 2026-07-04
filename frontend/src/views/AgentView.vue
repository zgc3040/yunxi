<template>
  <MobileLayout :show-tabbar="false">
    <div class="agent-page">
      <header class="agent-header">
        <button type="button" class="back-button" @click="router.back()" aria-label="返回">
          <span></span>
        </button>
        <div class="agent-hero">
          <small>云羲AI代理计划</small>
          <h1>立即升级为代理</h1>
          <p>开通后享受代理权益，适合推广与长期使用</p>
        </div>
      </header>

      <main class="agent-content">
        <h2>选择代理套餐</h2>
        <button
          v-for="item in packages"
          :key="item.id"
          class="agent-plan"
          :class="{ selected: selectedId === item.id }"
          type="button"
          @click="selectPackage(item)"
        >
          <span class="plan-top">
            <span v-if="item.badgeText" class="plan-badge">{{ item.badgeText }}</span>
            <span v-else class="plan-badge muted">代理套餐</span>
            <span v-if="selectedId === item.id" class="selected-pill">已选择</span>
          </span>
          <strong>{{ item.name }}</strong>
          <span class="price-row">
            <span class="price"><em>￥</em>{{ formatPrice(item.price) }}</span>
            <del v-if="item.originalPrice">原价 ￥{{ formatPrice(item.originalPrice) }}</del>
          </span>
          <ul>
            <li v-for="text in benefitList(item)" :key="text">{{ text }}</li>
          </ul>
        </button>

        <div v-if="!loading && packages.length === 0" class="empty-card">
          暂无可用代理套餐
        </div>

        <section class="notice-card">
          <h2>{{ noticeTitle }}</h2>
          <div class="notice-content">
            <p v-for="item in noticeParagraphs" :key="item">{{ item }}</p>
          </div>
        </section>
      </main>

      <footer class="agent-checkout">
        <div>
          <span>{{ selectedPackage?.name || '请选择套餐' }}</span>
          <strong v-if="selectedPackage">￥{{ formatPrice(selectedPackage.price) }}</strong>
        </div>
        <button class="open-button" type="button" :disabled="!selectedPackage" @click="openPay">
          立即开通
        </button>
      </footer>
    </div>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getAgentPackages, type MemberPackage } from '@/api/member';
import { getContent } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

const router = useRouter();
const appCache = useAppCacheStore();
const packages = ref<MemberPackage[]>([]);
const selectedId = ref<number | null>(null);
const loading = ref(false);
const noticeTitle = ref('代理开通须知');
const noticeContent = ref('推广期间必须遵守国家相关法律法规，遵守微信平台相关规则，不能违反任何法律法规和相关规则。\n\n必须以真实产品情况进行推广，不能过分夸大宣传或作出虚假承诺。');
const selectedPackage = computed(() => packages.value.find((item) => item.id === selectedId.value) || null);
const noticeParagraphs = computed(() => noticeContent.value.split(/\n+/).map((item) => item.trim()).filter(Boolean));

onMounted(() => {
  appCache.hydrate();
  applyCachedAgentPage();
  loadPackages();
  loadNotice();
});

async function loadPackages() {
  loading.value = true;
  try {
    const result = await getAgentPackages();
    packages.value = result.data;
    appCache.set('agent-packages', result.data);
    selectedId.value = result.data[0]?.id ?? null;
  } finally {
    loading.value = false;
  }
}

async function loadNotice() {
  try {
    const result = await getContent('AGENT_NOTICE');
    noticeTitle.value = result.data.title || noticeTitle.value;
    noticeContent.value = result.data.content || noticeContent.value;
    appCache.set('content:AGENT_NOTICE', result.data);
  } catch {
    // Keep the built-in notice when the backend has not migrated yet.
  }
}

function applyCachedAgentPage() {
  const cachedPackages = appCache.get<MemberPackage[]>('agent-packages');
  if (cachedPackages?.length) {
    packages.value = cachedPackages;
    selectedId.value = cachedPackages[0]?.id ?? null;
  }
  const cachedNotice = appCache.get<{ title?: string; content?: string }>('content:AGENT_NOTICE');
  if (cachedNotice) {
    noticeTitle.value = cachedNotice.title || noticeTitle.value;
    noticeContent.value = cachedNotice.content || noticeContent.value;
  }
}

function selectPackage(item: MemberPackage) {
  selectedId.value = item.id;
}

function openPay() {
  if (!selectedPackage.value) {
    return;
  }
  router.push({ path: '/agent/pay', query: { packageId: selectedPackage.value.id } });
}

function formatPrice(value: number) {
  const numeric = Number(value);
  return Number.isInteger(numeric) ? String(numeric) : numeric.toFixed(1);
}

function benefitList(item: MemberPackage) {
  const benefits = item.description
    ? item.description
      .split(/[；;。]/)
      .map((text) => text.trim())
      .filter((text) => !isGiftMemberText(text))
      .filter((text) => !isCommissionText(text))
      .filter(Boolean)
    : [item.validDays <= 0 ? '永久代理权益' : `${item.validDays}天代理权益`];
  if (item.giftMemberDays != null) {
    benefits.push(item.giftMemberDays <= 0 ? '赠送永久会员' : `赠送${item.giftMemberDays}天会员`);
  }
  if (item.commissionRate != null && Number(item.commissionRate) > 0) {
    benefits.push(`下级会员消费${formatRate(item.commissionRate)}%奖励`);
  }
  return benefits;
}

function formatRate(value: number | string) {
  const rate = Number(value);
  if (!Number.isFinite(rate)) {
    return '0';
  }
  return rate % 1 === 0 ? String(rate) : rate.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}

function isGiftMemberText(text: string) {
  return /赠送.*会员|会员.*赠送/.test(text);
}

function isCommissionText(text: string) {
  return /奖励|分成|佣金/.test(text);
}
</script>

<style scoped>
.agent-page {
  --agent-bg: linear-gradient(180deg, #eef5ff 0%, #f7fbff 46%, #f4f8fd 100%);
  --agent-text: #0d1b35;
  --agent-title: #10192e;
  --agent-subtitle: #63728a;
  --agent-back-bg: rgba(255, 255, 255, 0.88);
  --agent-back-color: #0d1b35;
  --agent-hero-bg: linear-gradient(135deg, #3f7df1 0%, #4f9ee9 52%, #58c3d4 100%);
  --agent-hero-text: #fff;
  --agent-card-bg: rgba(255, 255, 255, 0.94);
  --agent-card-border: rgba(39, 116, 255, 0.13);
  --agent-card-shadow: 0 14px 34px rgba(52, 82, 130, 0.12);
  --agent-card-selected-border: rgba(39, 116, 255, 0.88);
  --agent-card-selected-shadow: 0 16px 36px rgba(46, 111, 232, 0.16), inset 0 0 0 1px rgba(39, 116, 255, 0.22);
  --agent-strong: #12213b;
  --agent-price: #f05d6c;
  --agent-original: #748096;
  --agent-benefit: #263957;
  --agent-notice-bg: rgba(255, 255, 255, 0.86);
  --agent-notice-text: #5f6d82;
  --agent-notice-title: #12213b;
  --agent-accent: #2d7cff;
  min-height: 100vh;
  overflow-x: hidden;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) -82px;
  padding: clamp(16px, 5vw, 22px) clamp(12px, 4vw, 16px) calc(112px + env(safe-area-inset-bottom));
  background: var(--agent-bg);
  color: var(--agent-text);
}

.agent-header {
  position: relative;
  display: grid;
  gap: clamp(12px, 4vw, 16px);
  margin-bottom: clamp(18px, 6vw, 24px);
}

.back-button {
  display: grid;
  width: clamp(38px, 11vw, 42px);
  height: clamp(38px, 11vw, 42px);
  place-items: center;
  border: 0;
  border-radius: 50%;
  background: var(--agent-back-bg);
  box-shadow: var(--agent-card-shadow);
}

.back-button span {
  width: 11px;
  height: 11px;
  border-bottom: 3px solid var(--agent-back-color);
  border-left: 3px solid var(--agent-back-color);
  transform: rotate(45deg);
}

.agent-hero {
  position: relative;
  overflow: hidden;
  border-radius: 8px;
  padding: clamp(22px, 7vw, 30px) clamp(18px, 6vw, 24px);
  background: var(--agent-hero-bg);
  box-shadow: var(--agent-card-shadow);
  color: var(--agent-hero-text);
}

.agent-hero::after {
  position: absolute;
  top: -36px;
  right: -36px;
  width: clamp(118px, 38vw, 158px);
  height: clamp(118px, 38vw, 158px);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.13);
  content: "";
}

.agent-hero small {
  display: block;
  margin-bottom: clamp(8px, 3vw, 12px);
  color: rgba(255, 255, 255, 0.84);
  font-size: clamp(12px, 3.4vw, 14px);
  font-weight: 650;
}

.agent-header h1 {
  margin: 0;
  color: inherit;
  font-size: clamp(25px, 7.5vw, 31px);
  font-weight: 800;
  letter-spacing: 0;
}

.agent-header p {
  max-width: 78%;
  margin: clamp(8px, 3vw, 12px) 0 0;
  color: rgba(255, 255, 255, 0.86);
  font-size: clamp(13px, 3.8vw, 15px);
  line-height: 1.55;
}

.agent-content {
  display: grid;
  gap: clamp(12px, 4vw, 16px);
}

.agent-content > h2 {
  margin: 0;
  color: var(--agent-title);
  font-size: clamp(18px, 5.2vw, 21px);
  font-weight: 650;
}

.agent-plan {
  position: relative;
  display: grid;
  gap: clamp(10px, 3vw, 13px);
  overflow: hidden;
  min-height: clamp(184px, 54vw, 218px);
  border: 1px solid var(--agent-card-border);
  border-radius: 8px;
  padding: clamp(16px, 5vw, 20px);
  background: var(--agent-card-bg);
  box-shadow: var(--agent-card-shadow);
  color: inherit;
  text-align: left;
}

.agent-plan.selected {
  border-color: var(--agent-card-selected-border);
  box-shadow: var(--agent-card-selected-shadow);
}

.plan-top,
.price-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.plan-top {
  justify-content: space-between;
}

.plan-badge,
.selected-pill {
  display: inline-flex;
  min-height: 26px;
  align-items: center;
  border-radius: 13px;
  padding: 0 10px;
  font-size: clamp(11px, 3.2vw, 12px);
  font-weight: 700;
}

.plan-badge {
  background: color-mix(in srgb, var(--agent-price) 14%, var(--agent-card-bg));
  color: var(--agent-price);
}

.plan-badge.muted {
  background: color-mix(in srgb, var(--agent-accent) 12%, var(--agent-card-bg));
  color: var(--agent-accent);
}

.selected-pill {
  background: var(--agent-accent);
  color: #fff;
}

.agent-plan strong {
  color: var(--agent-strong);
  font-size: clamp(19px, 5.6vw, 22px);
  font-weight: 800;
  line-height: 1.25;
}

.price {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
  color: var(--agent-price);
  font-size: clamp(34px, 10.5vw, 44px);
  font-weight: 900;
  line-height: 1;
}

.price em {
  font-size: clamp(15px, 4.8vw, 19px);
  font-style: normal;
}

.agent-plan del {
  position: static;
  color: var(--agent-original);
  font-size: clamp(12px, 3.6vw, 14px);
}

.agent-plan ul {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.agent-plan li {
  position: relative;
  padding-left: 18px;
  color: var(--agent-benefit);
  font-size: clamp(13px, 3.8vw, 15px);
  font-weight: 500;
  line-height: 1.48;
}

.agent-plan li::before {
  position: absolute;
  top: 8px;
  left: 0;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #22c59e;
  content: "";
}

.open-button {
  width: 100%;
  height: clamp(46px, 13vw, 52px);
  border: 0;
  border-radius: 26px;
  background: var(--agent-accent);
  color: #fff;
  font-size: clamp(16px, 4.7vw, 18px);
  font-weight: 800;
}

.open-button:disabled {
  opacity: 0.56;
}

.notice-card,
.empty-card {
  border: 1px solid var(--agent-card-border);
  border-radius: 8px;
  padding: clamp(17px, 5vw, 22px);
  background: var(--agent-notice-bg);
  color: var(--agent-notice-text);
}

.notice-card h2 {
  margin: 0 0 16px;
  color: var(--agent-notice-title);
  font-size: clamp(17px, 4.8vw, 19px);
  text-align: left;
}

.notice-content {
  display: grid;
  gap: 10px;
}

.notice-card p {
  margin: 0;
  font-size: clamp(13px, 3.8vw, 14px);
  line-height: 1.75;
}

.empty-card {
  display: grid;
  min-height: 120px;
  place-items: center;
}

.agent-checkout {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 12;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(118px, 38vw);
  align-items: center;
  gap: clamp(10px, 3vw, 14px);
  padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid color-mix(in srgb, var(--agent-card-border) 80%, transparent);
  background: color-mix(in srgb, var(--agent-card-bg) 97%, transparent);
  box-shadow: 0 -10px 28px rgba(30, 62, 110, 0.08);
  backdrop-filter: blur(14px);
}

.agent-checkout > div {
  min-width: 0;
}

.agent-checkout span,
.agent-checkout strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.agent-checkout span {
  color: var(--agent-subtitle);
  font-size: clamp(12px, 3.5vw, 13px);
  line-height: 1.3;
}

.agent-checkout strong {
  margin-top: 5px;
  color: var(--agent-price);
  font-size: clamp(19px, 5.4vw, 22px);
  font-weight: 850;
  line-height: 1.1;
}

.agent-checkout .open-button {
  height: clamp(44px, 12vw, 48px);
  border-radius: 24px;
  font-size: clamp(15px, 4.4vw, 17px);
  box-shadow: 0 8px 18px color-mix(in srgb, var(--agent-accent) 24%, transparent);
}

@media (prefers-color-scheme: dark) {
  .agent-page {
    --agent-bg: linear-gradient(180deg, #090f1e 0%, #0f1727 48%, #080d17 100%);
    --agent-text: #e8eefc;
    --agent-title: rgba(255, 255, 255, 0.94);
    --agent-subtitle: rgba(255, 255, 255, 0.78);
    --agent-back-bg: rgba(255, 255, 255, 0.08);
    --agent-back-color: #fff;
    --agent-hero-bg: linear-gradient(135deg, #213d8f 0%, #245d9b 54%, #247b85 100%);
    --agent-card-bg: rgba(20, 29, 45, 0.92);
    --agent-card-border: rgba(128, 162, 224, 0.18);
    --agent-card-shadow: 0 16px 36px rgba(0, 0, 0, 0.28);
    --agent-card-selected-border: rgba(80, 143, 255, 0.86);
    --agent-card-selected-shadow: 0 16px 36px rgba(0, 0, 0, 0.32), inset 0 0 0 1px rgba(80, 143, 255, 0.24);
    --agent-strong: rgba(255, 255, 255, 0.9);
    --agent-price: #ff7c8c;
    --agent-original: rgba(255, 255, 255, 0.7);
    --agent-benefit: rgba(255, 255, 255, 0.8);
    --agent-notice-bg: rgba(20, 29, 45, 0.9);
    --agent-notice-text: rgba(255, 255, 255, 0.74);
    --agent-notice-title: rgba(255, 255, 255, 0.92);
    --agent-accent: #5f9bff;
  }
}
</style>
