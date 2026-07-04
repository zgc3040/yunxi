<template>
  <MobileLayout :show-tabbar="false">
    <section class="reward-page">
      <header class="reward-header">
        <button type="button" aria-label="返回" @click="router.back()"><span></span></button>
        <h1>奖励订单</h1>
      </header>

      <section class="reward-summary">
        <button class="reward-rule-link" type="button" @click="openRewardRules">奖励说明</button>
        <div>
          <span>奖励订单(笔)</span>
          <strong>{{ summary?.totalOrders || 0 }}</strong>
        </div>
        <dl>
          <div>
            <dt>订单金额</dt>
            <dd>¥{{ formatAmount(summary?.totalOrderAmount) }}</dd>
          </div>
          <div>
            <dt>奖励金额</dt>
            <dd>¥{{ formatAmount(summary?.totalRewardAmount) }}</dd>
          </div>
        </dl>
      </section>

      <nav class="status-tabs" aria-label="订单状态">
        <button
          v-for="item in statusTabs"
          :key="item.value"
          type="button"
          :class="{ active: activeStatus === item.value }"
          @click="activeStatus = item.value"
        >
          {{ item.label }}
        </button>
      </nav>

      <nav class="time-tabs" aria-label="时间筛选">
        <button
          v-for="item in timeTabs"
          :key="item.value"
          type="button"
          :class="{ active: activeTime === item.value }"
          @click="activeTime = item.value"
        >
          {{ item.label }}
        </button>
      </nav>

      <section class="order-list">
        <article v-for="item in records" :key="item.id" class="order-item">
          <div class="order-main">
            <div>
              <strong>{{ item.packageName }}</strong>
              <span>{{ item.platformReward === 1 && item.remark ? `备注：${item.remark}` : (item.createdAt || '-') }}</span>
            </div>
            <em :class="`status-${item.status}`">{{ statusText(item.status) }}</em>
          </div>

          <div class="order-money">
            <div v-if="item.platformReward !== 1">
              <span>订单金额</span>
              <strong>¥{{ formatAmount(item.orderAmount) }}</strong>
            </div>
            <div v-else>
              <span>奖励来源</span>
              <strong>{{ item.packageName }}</strong>
            </div>
            <div>
              <span>奖励金额</span>
              <strong class="reward-amount">+¥{{ formatAmount(item.commissionAmount) }}</strong>
            </div>
          </div>

          <dl class="order-detail">
            <div v-if="item.platformReward === 1 && item.remark">
              <dt>备注</dt>
              <dd>{{ item.remark }}</dd>
            </div>
            <div v-else>
              <dt>客户账号</dt>
              <dd>{{ item.buyerAccount }}</dd>
            </div>
            <div v-if="item.platformReward !== 1">
              <dt>奖励比例</dt>
              <dd>{{ formatRate(item.commissionRate) }}%</dd>
            </div>
            <div>
              <dt>订单号</dt>
              <dd>{{ item.orderNo }}</dd>
            </div>
          </dl>
        </article>

        <div v-if="!loading && records.length === 0" class="empty-state">
          暂无奖励订单
        </div>
        <div v-if="loading" class="empty-state">
          加载中
        </div>
      </section>

      <div v-if="ruleDialogVisible" class="rule-dialog-mask" role="dialog" aria-modal="true" @click.self="ruleDialogVisible = false">
        <section class="rule-dialog">
          <h2>{{ rewardRules.title }}</h2>
          <div class="rule-content">{{ rewardRules.content }}</div>
          <button type="button" @click="ruleDialogVisible = false">知道了</button>
        </section>
      </div>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getAgentRewardOrders, type AgentIncomeRecord, type AgentRewardOrdersSummary } from '@/api/user';
import { getContent, type ContentPage } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';

type RewardStatus = 'SETTLED' | 'PENDING';

const router = useRouter();
const appCache = useAppCacheStore();
const activeStatus = ref<'ALL' | RewardStatus>('ALL');
const activeTime = ref('ALL');
const loading = ref(false);
const summary = ref<AgentRewardOrdersSummary | null>(null);
const records = ref<AgentIncomeRecord[]>([]);
const ruleDialogVisible = ref(false);
const rewardRules = ref<ContentPage>({
  code: 'REWARD_RULES',
  title: '奖励说明',
  content: '1、奖励订单仅展示平台发放的奖励，包括后台手动奖励和系统自动奖励。\n2、客户开通会员产生的分成收入，请在收入明细中查看。\n3、奖励金额计入可提现收入，提现规则以平台页面展示为准。'
});

const statusTabs = [
  { label: '全部', value: 'ALL' },
  { label: '已结算', value: 'SETTLED' },
  { label: '待审核', value: 'PENDING' }
] as const;

const timeTabs = [
  { label: '本月', value: 'CURRENT' },
  { label: '上月', value: 'LAST' },
  { label: '近三个月', value: 'THREE_MONTHS' },
  { label: '全部', value: 'ALL' }
];

onMounted(() => {
  appCache.hydrate();
  applyCachedRewardRules();
  loadData();
  loadRewardRules();
});
watch([activeStatus, activeTime], loadData);

async function loadData() {
  loading.value = true;
  try {
    const result = await getAgentRewardOrders({
      status: activeStatus.value === 'ALL' ? undefined : activeStatus.value,
      timeRange: activeTime.value === 'ALL' ? undefined : activeTime.value
    });
    summary.value = result.data;
    records.value = result.data.records || [];
  } finally {
    loading.value = false;
  }
}

function statusText(status: RewardStatus) {
  const map: Record<RewardStatus, string> = {
    SETTLED: '已结算',
    PENDING: '待审核'
  };
  return map[status] || status;
}

async function loadRewardRules() {
  try {
    const result = await getContent('REWARD_RULES');
    rewardRules.value = {
      code: result.data.code,
      title: result.data.title || '奖励说明',
      content: result.data.content || rewardRules.value.content
    };
    appCache.set('content:REWARD_RULES', rewardRules.value);
  } catch {
    // Keep the built-in reward rules before the backend content is saved.
  }
}

function applyCachedRewardRules() {
  const cachedRules = appCache.get<ContentPage>('content:REWARD_RULES');
  if (cachedRules) {
    rewardRules.value = {
      code: cachedRules.code || 'REWARD_RULES',
      title: cachedRules.title || '奖励说明',
      content: cachedRules.content || rewardRules.value.content
    };
  }
}

function openRewardRules() {
  ruleDialogVisible.value = true;
  loadRewardRules();
}

function formatAmount(value?: number | string) {
  const amount = Number(value || 0);
  if (!Number.isFinite(amount)) {
    return '0';
  }
  return amount % 1 === 0 ? String(amount) : amount.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}

function formatRate(value: number | string) {
  const rate = Number(value || 0);
  if (!Number.isFinite(rate)) {
    return '0';
  }
  return rate % 1 === 0 ? String(rate) : rate.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}
</script>

<style scoped>
.reward-page {
  min-height: auto;
  margin: 0;
  padding: 0 0 32px;
  background: transparent;
  color: var(--app-text);
}

.reward-header {
  display: grid;
  grid-template-columns: 42px 1fr 42px;
  align-items: center;
  min-height: 46px;
}

.reward-header button {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 0;
  background: transparent;
}

.reward-header span {
  width: 15px;
  height: 15px;
  border-bottom: 2px solid var(--app-text);
  border-left: 2px solid var(--app-text);
  transform: rotate(45deg);
}

.reward-header h1 {
  margin: 0;
  font-size: clamp(19px, 5.4vw, 23px);
  text-align: center;
}

.reward-summary {
  position: relative;
  display: grid;
  gap: 22px;
  margin-top: 14px;
  border-radius: 8px;
  padding: 24px 20px;
  background: linear-gradient(135deg, #f2ad31 0%, #ef6d7d 100%);
  box-shadow: 0 8px 18px rgba(201, 112, 53, 0.13);
  color: #fff;
}

.reward-rule-link {
  position: absolute;
  top: 18px;
  right: 18px;
  border: 0;
  padding: 0;
  background: transparent;
  color: rgba(255, 255, 255, 0.9);
  font-size: 13px;
  line-height: 1;
}

.reward-summary span,
.reward-summary dt {
  color: rgba(255, 255, 255, 0.78);
  font-size: 13px;
}

.reward-summary strong {
  display: block;
  margin-top: 10px;
  font-size: clamp(38px, 11vw, 52px);
  font-weight: 650;
}

.reward-summary dl {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin: 0;
}

.reward-summary dl > div {
  border-radius: 8px;
  padding: 14px;
  background: rgba(255, 255, 255, 0.14);
}

.reward-summary dd {
  margin: 8px 0 0;
  font-size: clamp(20px, 5.8vw, 24px);
  font-weight: 600;
}

.status-tabs,
.time-tabs {
  display: grid;
  gap: 8px;
  margin-top: 14px;
}

.status-tabs {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.time-tabs {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.status-tabs button,
.time-tabs button {
  height: 38px;
  border: 1px solid transparent;
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text-muted);
  font-size: 13px;
  box-shadow: none;
}

.status-tabs button.active,
.time-tabs button.active {
  border-color: color-mix(in srgb, var(--app-danger) 42%, var(--app-border));
  background: color-mix(in srgb, var(--app-danger) 14%, var(--app-surface));
  color: var(--app-danger);
}

.order-list {
  display: grid;
  gap: 12px;
  margin-top: 14px;
}

.order-item {
  border-radius: 8px;
  padding: 16px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  contain: layout paint style;
  content-visibility: auto;
  contain-intrinsic-size: 210px;
}

.order-main {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.order-main strong,
.order-main span {
  display: block;
}

.order-main strong {
  color: var(--app-text);
  font-size: 16px;
  font-weight: 600;
}

.order-main span {
  margin-top: 6px;
  color: var(--app-text-subtle);
  font-size: 12px;
}

.order-main em {
  flex: 0 0 auto;
  border-radius: 999px;
  padding: 5px 10px;
  font-size: 12px;
  font-style: normal;
}

.status-SETTLED {
  background: color-mix(in srgb, var(--app-success) 16%, var(--app-surface));
  color: var(--app-success);
}

.status-PENDING {
  background: color-mix(in srgb, var(--app-warning) 17%, var(--app-surface));
  color: var(--app-warning);
}

.order-money {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 16px;
}

.order-money > div {
  border-radius: 8px;
  padding: 13px;
  background: var(--app-surface-soft);
}

.order-money span {
  display: block;
  color: var(--app-text-subtle);
  font-size: 12px;
}

.order-money strong {
  display: block;
  margin-top: 8px;
  color: var(--app-text);
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 650;
}

.order-money .reward-amount {
  color: var(--app-danger);
}

.order-detail {
  display: grid;
  gap: 10px;
  margin: 14px 0 0;
  border-top: 1px solid var(--app-border);
  padding-top: 12px;
}

.order-detail div {
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr);
  gap: 10px;
  align-items: start;
}

.order-detail dt,
.order-detail dd {
  margin: 0;
  font-size: 13px;
  line-height: 1.5;
}

.order-detail dt {
  color: var(--app-text-subtle);
}

.order-detail dd {
  overflow-wrap: anywhere;
  color: var(--app-text-muted);
}

.empty-state {
  display: grid;
  min-height: 120px;
  place-items: center;
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text-subtle);
}

.rule-dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: grid;
  place-items: center;
  padding: 24px;
  background: color-mix(in srgb, #000 42%, transparent);
}

.rule-dialog {
  display: grid;
  width: min(100%, 336px);
  max-height: min(78vh, 620px);
  gap: 14px;
  border-radius: 8px;
  padding: 22px 20px 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.rule-dialog h2 {
  margin: 0;
  color: var(--app-text);
  font-size: 19px;
  font-weight: 600;
  text-align: center;
}

.rule-content {
  max-height: 52vh;
  overflow-y: auto;
  color: var(--app-text-muted);
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.rule-dialog button {
  height: 42px;
  border: 0;
  border-radius: 8px;
  background: var(--app-danger);
  color: #fff;
  font-size: 15px;
}

@media (max-width: 360px) {
  .status-tabs button,
  .time-tabs button {
    font-size: 12px;
  }
}

</style>
