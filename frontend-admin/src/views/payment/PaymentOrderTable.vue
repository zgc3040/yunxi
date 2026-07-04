<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>{{ title }}</span>
        <div class="toolbar">
          <el-input v-model="keyword" clearable placeholder="订单号/用户/套餐" style="width: 220px" @keyup.enter="loadData" />
          <el-select v-model="status" clearable placeholder="订单状态" style="width: 140px">
            <el-option label="待支付" value="PENDING" />
            <el-option label="已支付" value="PAID" />
            <el-option label="支付失败" value="FAILED" />
            <el-option label="退款中" value="REFUNDING" />
            <el-option label="已退款" value="REFUNDED" />
            <el-option label="退款失败" value="REFUND_FAILED" />
          </el-select>
          <el-select v-model="payMethod" clearable placeholder="支付方式" style="width: 130px">
            <el-option label="微信支付" value="WECHAT" />
            <el-option label="支付宝" value="ALIPAY" />
          </el-select>
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="handleBatchDelete">批量删除</el-button>
          <el-button type="primary" @click="loadData">查询</el-button>
        </div>
      </div>
    </template>

    <el-table
      class="payment-order-table"
      :data="records"
      v-loading="loading"
      border
      row-key="id"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="44" align="center" />
      <el-table-column label="ID" width="56" align="center">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单号" min-width="168" show-overflow-tooltip />
      <el-table-column prop="username" label="用户" width="100" show-overflow-tooltip />
      <el-table-column label="套餐" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="package-cell">
            <span class="package-name">{{ row.packageName }}</span>
            <el-tag size="small" class="type-tag" :type="row.packageType === 'AGENT' ? 'warning' : 'success'">
              {{ row.packageType === 'AGENT' ? '代理' : '会员' }}
            </el-tag>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="支付方式" width="96" align="center">
        <template #default="{ row }">{{ payMethodText(row.payMethod) }}</template>
      </el-table-column>
      <el-table-column label="金额" width="92" align="left">
        <template #default="{ row }">￥{{ Number(row.amount || 0).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="96" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="thirdTradeNo" label="三方流水号" min-width="132" show-overflow-tooltip />
      <el-table-column prop="createdAt" label="创建时间" width="138" show-overflow-tooltip />
      <el-table-column prop="paidAt" label="支付时间" width="138" show-overflow-tooltip />
      <el-table-column label="操作" width="76" fixed="right" align="center">
        <template #default="{ row }">
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next"
      :current-page="page"
      :page-size="pageSize"
      :total="total"
      @current-change="handlePageChange"
    />
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeletePaymentOrders,
  deletePaymentOrder,
  getPaymentOrders,
  getPaymentRefunds,
  type AdminPaymentOrder
} from '@/api/admin';

const props = defineProps<{
  title: string;
  mode: 'orders' | 'refunds';
}>();

const records = ref<AdminPaymentOrder[]>([]);
const loading = ref(false);
const keyword = ref('');
const status = ref('');
const payMethod = ref('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
const selectedIds = ref<number[]>([]);
let searchTimer: number | undefined;

onMounted(loadData);

watch([keyword, status, payMethod], () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(() => {
    page.value = 1;
    loadData();
  }, 300);
});

async function loadData() {
  loading.value = true;
  try {
    const params = { page: page.value, pageSize, keyword: keyword.value, status: status.value, payMethod: payMethod.value };
    const result = props.mode === 'refunds' ? await getPaymentRefunds(params) : await getPaymentOrders(params);
    records.value = result.data.records;
    total.value = result.data.total;
  } finally {
    loading.value = false;
  }
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}

async function handleDelete(row: AdminPaymentOrder) {
  try {
    await ElMessageBox.confirm(`确定删除订单「${row.orderNo}」吗？`, '删除订单', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    });
  } catch {
    return;
  }
  await deletePaymentOrder(row.id);
  ElMessage.success('已删除');
  if (records.value.length === 1 && page.value > 1) {
    page.value -= 1;
  }
  loadData();
}

function handleSelectionChange(rows: AdminPaymentOrder[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function handleBatchDelete() {
  if (!selectedIds.value.length) {
    return;
  }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 个订单吗？`, '批量删除订单', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    });
  } catch {
    return;
  }
  await batchDeletePaymentOrders(selectedIds.value);
  ElMessage.success('已删除');
  if (selectedIds.value.length >= records.value.length && page.value > 1) {
    page.value -= 1;
  }
  selectedIds.value = [];
  loadData();
}

function payMethodText(value: string) {
  return value === 'WECHAT' ? '微信支付' : value === 'ALIPAY' ? '支付宝' : value;
}

function statusText(value: string) {
  const map: Record<string, string> = {
    PENDING: '待支付',
    PAID: '已支付',
    FAILED: '支付失败',
    CLOSED: '已关闭',
    REFUNDING: '退款中',
    REFUNDED: '已退款',
    REFUND_FAILED: '退款失败'
  };
  return map[value] || value;
}

function statusType(value: string) {
  if (value === 'PAID') return 'success';
  if (value === 'PENDING') return 'warning';
  if (value === 'REFUNDED') return 'info';
  if (value === 'REFUNDING') return 'primary';
  return 'danger';
}
</script>

<style scoped>
.package-cell {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  max-width: 100%;
  align-items: center;
  gap: 8px;
}

.package-name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.type-tag {
  flex: 0 0 auto;
}

.payment-order-table :deep(.el-table__cell) {
  padding: 7px 0;
}

.payment-order-table :deep(.cell) {
  padding: 0 8px;
  line-height: 20px;
}
</style>
