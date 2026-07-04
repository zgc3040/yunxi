<template>
  <section class="report-page" v-loading="loading">
    <div class="report-grid">
      <el-card v-for="item in cards" :key="item.label" shadow="never" class="report-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </el-card>
    </div>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>支付渠道收入</span>
          <el-button type="primary" plain @click="load">刷新</el-button>
        </div>
      </template>
      <el-table :data="channelRows" border>
        <el-table-column prop="name" label="支付渠道" />
        <el-table-column prop="amount" label="已支付金额" />
      </el-table>
    </el-card>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { getPaymentReport, type AdminPaymentReport } from '@/api/admin';

const loading = ref(false);
const report = ref<AdminPaymentReport>({
  totalOrders: 0,
  pendingOrders: 0,
  paidOrders: 0,
  refundOrders: 0,
  totalAmount: 0,
  todayAmount: 0,
  wechatAmount: 0,
  alipayAmount: 0
});

const cards = computed(() => [
  { label: '订单总数', value: report.value.totalOrders },
  { label: '待支付订单', value: report.value.pendingOrders },
  { label: '已支付订单', value: report.value.paidOrders },
  { label: '退款订单', value: report.value.refundOrders },
  { label: '累计收入', value: money(report.value.totalAmount) },
  { label: '今日收入', value: money(report.value.todayAmount) }
]);

const channelRows = computed(() => [
  { name: '微信支付', amount: money(report.value.wechatAmount) },
  { name: '支付宝', amount: money(report.value.alipayAmount) }
]);

onMounted(load);

async function load() {
  loading.value = true;
  try {
    const result = await getPaymentReport();
    report.value = result.data;
  } finally {
    loading.value = false;
  }
}

function money(value: number) {
  return `￥${Number(value || 0).toFixed(2)}`;
}
</script>

<style scoped>
.report-page {
  display: grid;
  gap: 16px;
}

.report-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
}

.report-card {
  min-height: 116px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
