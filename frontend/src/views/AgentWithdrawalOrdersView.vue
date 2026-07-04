<template>
  <MobileLayout :show-tabbar="false">
    <section class="withdraw-orders-page">
      <header class="withdraw-orders-header">
        <button type="button" aria-label="返回" @click="router.back()"><span></span></button>
        <h1>提现订单</h1>
      </header>

      <section class="summary-card">
        <span>累计提现(元)</span>
        <strong>{{ formatAmount(totalAmount) }}</strong>
      </section>

      <section class="records-card">
        <div v-if="loading" class="empty-record">加载中</div>
        <div v-else-if="!summary?.records?.length" class="empty-record">暂无提现订单</div>
        <article v-for="item in summary?.records || []" :key="item.id" class="record-item">
          <div>
            <strong>￥{{ formatAmount(item.actualAmount) }}</strong>
            <span>{{ item.createdAt }}</span>
            <small>{{ item.orderNo }}</small>
          </div>
          <em :class="`status-${item.status}`">{{ statusText(item.status) }}</em>
        </article>
      </section>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getWithdrawals, type WithdrawalSummary } from '@/api/user';

const router = useRouter();
const summary = ref<WithdrawalSummary | null>(null);
const loading = ref(false);

const totalAmount = computed(() => {
  return (summary.value?.records || []).reduce((total, item) => total + Number(item.actualAmount || 0), 0);
});

onMounted(loadData);

async function loadData() {
  loading.value = true;
  try {
    const result = await getWithdrawals({ all: true });
    summary.value = result.data;
  } finally {
    loading.value = false;
  }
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
.withdraw-orders-page {
  min-height: 100vh;
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) -82px;
  padding: clamp(16px, 5vw, 22px) clamp(14px, 4vw, 18px) 32px;
  background: var(--app-bg);
  color: var(--app-text);
}

.withdraw-orders-header {
  display: grid;
  grid-template-columns: 42px 1fr 42px;
  align-items: center;
  min-height: 46px;
}

.withdraw-orders-header button {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 0;
  background: transparent;
}

.withdraw-orders-header span {
  width: 15px;
  height: 15px;
  border-bottom: 2px solid var(--app-text);
  border-left: 2px solid var(--app-text);
  transform: rotate(45deg);
}

.withdraw-orders-header h1 {
  margin: 0;
  color: var(--app-text);
  font-size: clamp(19px, 5.4vw, 23px);
  text-align: center;
}

.summary-card,
.records-card {
  margin-top: 14px;
  border-radius: 8px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.summary-card {
  padding: 22px;
}

.summary-card span {
  display: block;
  color: var(--app-text-subtle);
  font-size: 14px;
}

.summary-card strong {
  display: block;
  margin-top: 14px;
  color: var(--app-text);
  font-size: 34px;
  font-weight: 650;
}

.records-card {
  padding: 18px;
}

.empty-record {
  display: grid;
  min-height: 120px;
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

.record-item:first-of-type {
  border-top: 0;
}

.record-item strong,
.record-item span,
.record-item small {
  display: block;
}

.record-item strong {
  color: var(--app-text);
  font-size: 18px;
}

.record-item span,
.record-item small {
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
