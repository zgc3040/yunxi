<template>
  <MobileLayout :show-tabbar="false">
    <section class="income-page">
      <header class="income-header">
        <button type="button" aria-label="返回" @click="router.back()"><span></span></button>
        <h1>收入明细</h1>
      </header>

      <section class="summary-card">
        <div>
          <span>累计收入(元)</span>
        <strong>{{ formatAmount(summary?.totalIncome) }}</strong>
        </div>
        <dl>
          <div>
            <dt>可提现</dt>
            <dd>{{ formatAmount(summary?.withdrawableIncome) }}</dd>
          </div>
          <div>
            <dt>已提现</dt>
            <dd>{{ formatAmount(summary?.withdrawnIncome) }}</dd>
          </div>
        </dl>
      </section>

      <nav class="status-tabs" aria-label="收入状态">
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

      <section class="income-list">
        <article v-for="item in records" :key="item.id" class="income-item">
          <div class="income-main">
            <div>
              <strong>{{ incomeTitle(item) }}</strong>
              <span>{{ item.createdAt }}</span>
            </div>
            <em :class="`status-${item.status}`">{{ statusText(item.status) }}</em>
          </div>
          <div class="income-amount">
            <strong>+¥{{ formatAmount(item.commissionAmount) }}</strong>
            <span>{{ incomeDescription(item) }}</span>
          </div>
          <details>
            <summary>查看详情</summary>
            <p>订单号：{{ item.orderNo }}</p>
            <p v-if="item.platformReward === 1 && item.remark">备注：{{ item.remark }}</p>
            <p v-if="item.platformReward !== 1">客户账号：{{ item.buyerAccount }}</p>
            <p>结算说明：{{ item.platformReward === 1 ? `${item.packageName}已计入代理收入` : '会员订单支付成功后自动计入代理收入' }}</p>
          </details>
        </article>

        <div v-if="!loading && records.length === 0" class="empty-state">
          暂无收入记录
        </div>
        <div v-if="loading" class="empty-state">
          加载中
        </div>
      </section>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getAgentIncome, type AgentIncomeRecord, type AgentIncomeSummary } from '@/api/user';

type IncomeStatus = 'SETTLED' | 'PENDING';

const router = useRouter();
const activeStatus = ref<'ALL' | IncomeStatus>('ALL');
const activeTime = ref('ALL');
const loading = ref(false);
const summary = ref<AgentIncomeSummary | null>(null);
const records = ref<AgentIncomeRecord[]>([]);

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

onMounted(loadData);

watch([activeStatus, activeTime], loadData);

async function loadData() {
  loading.value = true;
  try {
    const result = await getAgentIncome({
      status: activeStatus.value === 'ALL' ? undefined : activeStatus.value,
      timeRange: activeTime.value === 'ALL' ? undefined : activeTime.value
    });
    summary.value = result.data;
    records.value = result.data.records || [];
  } finally {
    loading.value = false;
  }
}

function statusText(status: IncomeStatus) {
  const map: Record<IncomeStatus, string> = {
    SETTLED: '已结算',
    PENDING: '待审核'
  };
  return map[status];
}

function incomeTitle(item: AgentIncomeRecord) {
  if (item.platformReward === 1) {
    return item.packageName || '平台发放奖励';
  }
  return `${item.buyerAccount} 开通${item.packageName}`;
}

function incomeDescription(item: AgentIncomeRecord) {
  if (item.platformReward === 1) {
    return item.remark ? `奖励收入 · 备注：${item.remark}` : '奖励收入';
  }
  return `订单 ¥${formatAmount(item.orderAmount)} · ${formatRate(item.commissionRate)}% 分成`;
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
.income-page {
  min-height: auto;
  margin: 0;
  padding: 0 0 32px;
  background: transparent;
  color: var(--app-text);
}

.income-header {
  display: grid;
  grid-template-columns: 42px 1fr 42px;
  align-items: center;
  min-height: 46px;
}

.income-header button {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 0;
  background: transparent;
}

.income-header span {
  width: 15px;
  height: 15px;
  border-bottom: 2px solid var(--app-text);
  border-left: 2px solid var(--app-text);
  transform: rotate(45deg);
}

.income-header h1 {
  margin: 0;
  font-size: clamp(19px, 5.4vw, 23px);
  text-align: center;
}

.summary-card {
  display: grid;
  gap: 22px;
  margin-top: 14px;
  border-radius: 8px;
  padding: 24px 20px;
  background: linear-gradient(135deg, #1f87f5 0%, #24b9ac 100%);
  box-shadow: 0 8px 18px rgba(32, 122, 178, 0.14);
  color: #fff;
}

.summary-card span,
.summary-card dt {
  color: rgba(255, 255, 255, 0.76);
  font-size: 13px;
}

.summary-card strong {
  display: block;
  margin-top: 10px;
  font-size: clamp(34px, 10vw, 46px);
  font-weight: 650;
}

.summary-card dl {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin: 0;
}

.summary-card dl > div {
  border-radius: 8px;
  padding: 14px;
  background: rgba(255, 255, 255, 0.13);
}

.summary-card dd {
  margin: 8px 0 0;
  font-size: 22px;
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
  border-color: color-mix(in srgb, var(--app-primary) 42%, var(--app-border));
  background: var(--app-primary-soft);
  color: var(--app-primary);
}

.income-list {
  display: grid;
  gap: 12px;
  margin-top: 14px;
}

.income-item {
  border-radius: 8px;
  padding: 16px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  contain: layout paint style;
  content-visibility: auto;
  contain-intrinsic-size: 190px;
}

.income-main {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.income-main strong,
.income-main span {
  display: block;
}

.income-main strong {
  color: var(--app-text);
  font-size: 15px;
  font-weight: 600;
  line-height: 1.45;
}

.income-main span {
  margin-top: 6px;
  color: var(--app-text-subtle);
  font-size: 12px;
}

.income-main em {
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

.income-amount {
  margin-top: 16px;
}

.income-amount strong {
  display: block;
  color: var(--app-text);
  font-size: 26px;
  font-weight: 650;
}

.income-amount span {
  display: block;
  margin-top: 6px;
  color: var(--app-text-muted);
  font-size: 13px;
}

details {
  margin-top: 14px;
  border-top: 1px solid var(--app-border);
  padding-top: 12px;
  color: var(--app-text-muted);
  font-size: 13px;
}

summary {
  color: var(--app-primary);
  cursor: pointer;
}

details p {
  margin: 10px 0 0;
  line-height: 1.6;
}

.empty-state {
  display: grid;
  min-height: 120px;
  place-items: center;
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text-subtle);
}

@media (max-width: 360px) {
  .status-tabs button,
  .time-tabs button {
    font-size: 12px;
  }
}

</style>
