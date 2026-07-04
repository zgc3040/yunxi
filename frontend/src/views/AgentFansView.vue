<template>
  <MobileLayout :show-tabbar="false">
    <section class="fans-page">
      <header class="fans-header">
        <button type="button" aria-label="返回" @click="router.back()"><span></span></button>
        <h1>我的客户</h1>
      </header>

      <section class="fans-summary">
        <div class="summary-main">
          <span>累计客户(人)</span>
          <strong>{{ summary?.totalCustomers || 0 }}</strong>
        </div>
        <dl>
          <div>
            <dt>成交客户</dt>
            <dd>{{ summary?.paidCustomers || 0 }}</dd>
          </div>
          <div>
            <dt>贡献收入</dt>
            <dd>¥{{ formatAmount(summary?.totalCommissionAmount) }}</dd>
          </div>
        </dl>
      </section>

      <section class="fans-list">
        <article v-for="item in records" :key="item.userId" class="fan-item">
          <div class="fan-main">
            <span class="fan-avatar" :class="{ 'has-avatar': !!item.avatarUrl }">
              <img v-if="item.avatarUrl" :src="item.avatarUrl" alt="" />
              <em v-else>{{ avatarText(item) }}</em>
            </span>
            <div>
              <strong>{{ item.nickname || item.account }}</strong>
              <small>{{ item.account }}</small>
              <small>注册时间：{{ item.createdAt || '-' }}</small>
            </div>
            <i :class="{ paid: item.paidOrderCount > 0 }">
              {{ item.paidOrderCount > 0 ? '已付费' : '未付费' }}
            </i>
          </div>

          <div class="fan-stats">
            <div>
              <span>订单数</span>
              <strong>{{ item.paidOrderCount || 0 }}</strong>
            </div>
            <div>
              <span>消费金额</span>
              <strong>¥{{ formatAmount(item.totalOrderAmount) }}</strong>
            </div>
            <div>
              <span>贡献收入</span>
              <strong>¥{{ formatAmount(item.totalCommissionAmount) }}</strong>
            </div>
          </div>

          <div class="fan-tags">
            <span :class="{ active: item.isMember === 1 }">{{ memberText(item) }}</span>
            <span v-if="item.isAgent === 1" class="agent-tag">代理</span>
          </div>
        </article>

        <div v-if="!loading && records.length === 0" class="empty-state">
          暂无客户记录
        </div>
        <div v-if="loading" class="empty-state">
          加载中
        </div>
      </section>
    </section>
  </MobileLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getAgentCustomers, type AgentFanRecord, type AgentCustomersSummary } from '@/api/user';

const router = useRouter();
const loading = ref(false);
const summary = ref<AgentCustomersSummary | null>(null);
const records = ref<AgentFanRecord[]>([]);

onMounted(loadData);

async function loadData() {
  loading.value = true;
  try {
    const result = await getAgentCustomers();
    summary.value = result.data;
    records.value = result.data.records || [];
  } finally {
    loading.value = false;
  }
}

function memberText(item: AgentFanRecord) {
  if (item.isMember === 1) {
    return item.memberLevel || '会员';
  }
  return '普通用户';
}

function avatarText(item: AgentFanRecord) {
  const value = item.nickname || item.account || '客';
  return value.slice(0, 1).toUpperCase();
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
.fans-page {
  min-height: auto;
  margin: 0;
  padding: 0 0 32px;
  background: transparent;
  color: var(--app-text);
}

.fans-header {
  display: grid;
  grid-template-columns: 42px 1fr 42px;
  align-items: center;
  min-height: 46px;
}

.fans-header button {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 0;
  background: transparent;
}

.fans-header span {
  width: 15px;
  height: 15px;
  border-bottom: 2px solid var(--app-text);
  border-left: 2px solid var(--app-text);
  transform: rotate(45deg);
}

.fans-header h1 {
  margin: 0;
  font-size: clamp(19px, 5.4vw, 23px);
  text-align: center;
}

.fans-summary {
  display: grid;
  gap: 20px;
  margin-top: 14px;
  border-radius: 8px;
  padding: 24px 20px;
  background: linear-gradient(135deg, #2d8ac4 0%, #24b9ac 100%);
  box-shadow: 0 8px 18px rgba(32, 122, 178, 0.13);
  color: #fff;
}

.fans-summary span,
.fans-summary dt {
  color: rgba(255, 255, 255, 0.76);
  font-size: 13px;
}

.summary-main strong {
  display: block;
  margin-top: 10px;
  font-size: clamp(38px, 11vw, 52px);
  font-weight: 650;
}

.fans-summary dl {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin: 0;
}

.fans-summary dl > div {
  border-radius: 8px;
  padding: 14px;
  background: rgba(255, 255, 255, 0.13);
}

.fans-summary dd {
  margin: 8px 0 0;
  font-size: clamp(20px, 5.8vw, 24px);
  font-weight: 600;
}

.fans-list {
  display: grid;
  gap: 12px;
  margin-top: 14px;
}

.fan-item {
  border-radius: 8px;
  padding: 16px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  contain: layout paint style;
  content-visibility: auto;
  contain-intrinsic-size: 220px;
}

.fan-main {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: start;
  gap: 12px;
}

.fan-avatar {
  display: grid;
  width: 46px;
  height: 46px;
  place-items: center;
  overflow: hidden;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--app-primary-soft), color-mix(in srgb, var(--app-success) 16%, var(--app-surface)));
  color: var(--app-primary);
  font-style: normal;
  font-weight: 700;
}

.fan-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.fan-avatar em {
  font-style: normal;
}

.fan-main strong,
.fan-main small {
  display: block;
  min-width: 0;
}

.fan-main strong {
  overflow: hidden;
  color: var(--app-text);
  font-size: 16px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fan-main small {
  margin-top: 5px;
  overflow: hidden;
  color: var(--app-text-subtle);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fan-main i {
  flex: 0 0 auto;
  border-radius: 999px;
  padding: 5px 10px;
  background: var(--app-surface-soft);
  color: var(--app-text-muted);
  font-size: 12px;
  font-style: normal;
}

.fan-main i.paid {
  background: color-mix(in srgb, var(--app-success) 16%, var(--app-surface));
  color: var(--app-success);
}

.fan-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 16px;
  border-top: 1px solid var(--app-border);
  padding-top: 14px;
  text-align: center;
}

.fan-stats span,
.fan-stats strong {
  display: block;
}

.fan-stats span {
  color: var(--app-text-subtle);
  font-size: 12px;
}

.fan-stats strong {
  margin-top: 7px;
  color: var(--app-text);
  font-size: clamp(14px, 4vw, 17px);
  font-weight: 600;
}

.fan-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.fan-tags span {
  border-radius: 999px;
  padding: 5px 9px;
  background: var(--app-surface-soft);
  color: var(--app-text-muted);
  font-size: 12px;
}

.fan-tags span.active {
  background: color-mix(in srgb, var(--app-success) 16%, var(--app-surface));
  color: var(--app-success);
}

.fan-tags .agent-tag {
  background: color-mix(in srgb, var(--app-warning) 17%, var(--app-surface));
  color: var(--app-warning);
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
  .fan-main {
    grid-template-columns: auto minmax(0, 1fr);
  }

  .fan-main i {
    grid-column: 2;
    justify-self: start;
  }
}
</style>
