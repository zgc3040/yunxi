<template>
  <MobileLayout :show-tabbar="false">
    <section class="withdraw-page">
      <header class="withdraw-header">
        <button type="button" aria-label="返回" @click="router.back()"><span></span></button>
        <h1>申请提现</h1>
      </header>

      <section class="balance-card">
        <span>可提现金额(元)</span>
        <strong>{{ formatAmount(summary?.withdrawableIncome) }}</strong>
        <small>{{ summary?.alipayRealName || '' }} {{ summary?.alipayAccount || '' }}</small>
      </section>

      <section class="withdraw-card">
        <div class="mode-row">
          <button type="button" :class="{ active: mode === 'all' }" @click="mode = 'all'">全部提现</button>
          <button type="button" :class="{ active: mode === 'custom' }" @click="mode = 'custom'">其他金额</button>
        </div>
        <label class="amount-field">
          <span>￥</span>
          <input v-model="amountInput" :disabled="mode === 'all'" inputmode="decimal" placeholder="请输入提现金额" />
        </label>
        <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>
        <button class="submit-button" type="button" :disabled="submitting" @click="submitWithdrawal">
          {{ submitting ? '申请中' : '申请提现' }}
        </button>
      </section>

      <section class="records-card">
        <h2>提现订单</h2>
        <div v-if="!summary?.records?.length" class="empty-record">暂无提现订单</div>
        <article v-for="item in summary?.records || []" :key="item.id" class="record-item">
          <div>
            <strong>￥{{ formatAmount(item.actualAmount) }}</strong>
            <span>{{ item.createdAt }}</span>
          </div>
          <em :class="`status-${item.status}`">{{ statusText(item.status) }}</em>
        </article>
        <button v-if="summary?.records?.length" class="more-records" type="button" @click="openAllRecords">
          更多订单
        </button>
      </section>

      <section class="rules-card">
        <h2>{{ withdrawalRulesTitle }}</h2>
        <p>{{ withdrawalRulesContent }}</p>
      </section>

    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { createWithdrawal, getWithdrawals, type WithdrawalSummary } from '@/api/user';
import { getContent, type ContentPage } from '@/api/system';

const router = useRouter();
const summary = ref<WithdrawalSummary | null>(null);
const withdrawalRules = ref<ContentPage | null>(null);
const mode = ref<'all' | 'custom'>('all');
const amountInput = ref('');
const submitting = ref(false);
const errorMessage = ref('');
const defaultWithdrawalRulesTitle = '提现规则';
const defaultWithdrawalRulesContent = '1、请仔细核对您的提现信息，如果因信息填写错误导致转账失败或转给他人，责任自负；\n\n2、提现金额需大于等于1.0小于等于1000元之间的整数；\n\n3、提现需工作日1天的审核周期，审核通过后立即到账；\n\n4、提现手续费:3%；\n\n5、任务余额提现一天不超过1次。';

const availableAmount = computed(() => Number(summary.value?.withdrawableIncome || 0));
const withdrawalRulesTitle = computed(() => withdrawalRules.value?.title || defaultWithdrawalRulesTitle);
const withdrawalRulesContent = computed(() => withdrawalRules.value?.content || defaultWithdrawalRulesContent);

watch([mode, availableAmount], () => {
  if (mode.value === 'all') {
    amountInput.value = formatAmount(availableAmount.value);
  }
}, { immediate: true });

onMounted(() => {
  loadData();
  loadWithdrawalRules();
});

async function loadData() {
  const result = await getWithdrawals();
  summary.value = result.data;
  if (mode.value === 'all') {
    amountInput.value = formatAmount(result.data.withdrawableIncome);
  }
}

async function loadWithdrawalRules() {
  try {
    const result = await getContent('WITHDRAWAL_RULES');
    withdrawalRules.value = result.data;
  } catch {
    withdrawalRules.value = null;
  }
}

async function submitWithdrawal() {
  errorMessage.value = '';
  const amount = mode.value === 'all' ? availableAmount.value : Number(amountInput.value);
  if (!Number.isFinite(amount) || amount <= 0) {
    errorMessage.value = '请输入正确的提现金额';
    return;
  }
  if (amount > availableAmount.value) {
    errorMessage.value = '提现金额不能超过可提现金额';
    return;
  }
  submitting.value = true;
  try {
    const result = await createWithdrawal({ amount });
    summary.value = result.data;
    mode.value = 'all';
    amountInput.value = formatAmount(result.data.withdrawableIncome);
  } catch (error: any) {
    errorMessage.value = error?.message || '提现申请失败';
  } finally {
    submitting.value = false;
  }
}

function openAllRecords() {
  router.push('/agent/withdraw-orders');
}

function statusText(status: string) {
  const map: Record<string, string> = {
    PENDING_REVIEW: '待审核',
    PENDING_PAYMENT: '待打款',
    SUCCESS: '提现成功'
  };
  return map[status] || status;
}

function formatAmount(value?: number | string) {
  const amount = Number(value || 0);
  if (!Number.isFinite(amount)) {
    return '0';
  }
  return amount % 1 === 0 ? String(amount) : amount.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}
</script>

<style scoped>
.withdraw-page {
  min-height: 100vh;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) -82px;
  padding: clamp(16px, 5vw, 22px) clamp(14px, 4vw, 18px) 32px;
  background: var(--app-bg);
  color: var(--app-text);
}

.withdraw-header {
  display: grid;
  grid-template-columns: 42px 1fr 42px;
  align-items: center;
  min-height: 46px;
}

.withdraw-header button {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 0;
  background: transparent;
}

.withdraw-header span {
  width: 15px;
  height: 15px;
  border-bottom: 2px solid var(--app-text);
  border-left: 2px solid var(--app-text);
  transform: rotate(45deg);
}

.withdraw-header h1 {
  margin: 0;
  color: var(--app-text);
  font-size: clamp(19px, 5.4vw, 23px);
  text-align: center;
}

.balance-card,
.withdraw-card,
.records-card,
.rules-card {
  margin-top: 14px;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.balance-card {
  padding: 22px;
}

.balance-card span,
.balance-card small {
  display: block;
  color: var(--app-text-subtle);
  font-size: 14px;
}

.balance-card strong {
  display: block;
  margin: 14px 0;
  color: var(--app-text);
  font-size: 34px;
  font-weight: 650;
}

.withdraw-card {
  display: grid;
  gap: 16px;
  padding: 18px;
}

.mode-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.mode-row button {
  height: 40px;
  border: 1px solid var(--app-border);
  border-radius: 8px;
  background: var(--app-surface);
  color: var(--app-text);
}

.mode-row button.active {
  border-color: var(--app-primary);
  background: var(--app-primary-soft);
  color: var(--app-primary);
}

.amount-field {
  display: grid;
  grid-template-columns: auto 1fr;
  align-items: center;
  gap: 8px;
  height: 54px;
  border-bottom: 1px solid var(--app-border);
}

.amount-field span {
  color: var(--app-text);
  font-size: 24px;
}

.amount-field input {
  min-width: 0;
  border: 0;
  background: transparent;
  color: var(--app-text);
  font-size: 24px;
  outline: 0;
}

.amount-field input::placeholder {
  color: var(--app-text-subtle);
}

.submit-button {
  height: 46px;
  border: 0;
  border-radius: 23px;
  background: var(--app-primary);
  color: #fff;
  font-size: 16px;
}

.error-message {
  margin: 0;
  color: var(--app-danger);
  font-size: 14px;
}

.records-card,
.rules-card {
  padding: 18px;
}

.records-card h2,
.rules-card h2 {
  margin: 0 0 14px;
  color: var(--app-text);
  font-size: 18px;
}

.rules-card p {
  margin: 0;
  white-space: pre-line;
  color: var(--app-text-muted);
  font-size: 14px;
  line-height: 1.85;
}

.empty-record {
  display: grid;
  min-height: 80px;
  place-items: center;
  color: var(--app-text-subtle);
}

.record-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 14px 0;
  border-top: 1px solid var(--app-border);
}

.record-item strong,
.record-item span {
  display: block;
}

.record-item strong {
  color: var(--app-text);
  font-size: 18px;
}

.record-item span {
  margin-top: 6px;
  color: var(--app-text-subtle);
  font-size: 13px;
}

.record-item em {
  flex: 0 0 auto;
  border-radius: 999px;
  padding: 5px 10px;
  font-style: normal;
  font-size: 13px;
}

.more-records {
  display: block;
  width: 100%;
  padding-top: 12px;
  border-top: 1px solid var(--app-border);
  border-right: 0;
  border-bottom: 0;
  border-left: 0;
  background: transparent;
  color: var(--app-text-muted);
  font-size: 14px;
  text-align: center;
}

.status-PENDING_REVIEW {
  background: color-mix(in srgb, var(--app-warning) 16%, transparent);
  color: var(--app-warning);
}

.status-PENDING_PAYMENT {
  background: var(--app-primary-soft);
  color: var(--app-primary);
}

.status-SUCCESS {
  background: color-mix(in srgb, var(--app-success) 16%, transparent);
  color: var(--app-success);
}
</style>
