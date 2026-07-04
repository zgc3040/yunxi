<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>提现管理</span>
        <div class="toolbar">
          <el-input v-model="keyword" clearable placeholder="订单号/用户/姓名/账号" style="width: 240px" @keyup.enter="loadData" />
          <el-select v-model="status" placeholder="提现状态" style="width: 160px">
            <el-option label="全部" value="" />
            <el-option label="待审核" value="PENDING_REVIEW" />
            <el-option label="待打款" value="PENDING_PAYMENT" />
            <el-option label="打款成功" value="SUCCESS" />
          </el-select>
          <el-button @click="filterPendingPayment">审核通过待打款</el-button>
          <el-button type="primary" :disabled="!pendingReviewIds.length" @click="batchChangeStatus('PENDING_PAYMENT')">批量审核通过</el-button>
          <el-button type="success" :disabled="!pendingPaymentIds.length" @click="batchChangeStatus('SUCCESS')">批量打款成功</el-button>
          <el-button type="danger" plain :disabled="!selectedIds.length" @click="batchRemove">批量删除</el-button>
          <el-button type="success" @click="exportExcel">导出 Excel</el-button>
          <el-button type="primary" @click="loadData">查询</el-button>
        </div>
      </div>
    </template>

    <el-table :data="records" v-loading="loading" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="46" align="center" />
      <el-table-column label="ID" width="56" align="center">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="orderNo" label="提现单号" min-width="170" show-overflow-tooltip />
      <el-table-column prop="username" label="用户" width="110" show-overflow-tooltip />
      <el-table-column prop="realName" label="姓名" width="110" show-overflow-tooltip />
      <el-table-column prop="account" label="收款账号" min-width="170" show-overflow-tooltip />
      <el-table-column label="申请金额" width="110" align="left">
        <template #default="{ row }">￥{{ Number(row.amount || 0).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="申请时间" width="150" show-overflow-tooltip />
      <el-table-column label="操作" width="190" fixed="right" align="center">
        <template #default="{ row }">
          <el-button v-if="row.status === 'PENDING_REVIEW'" type="primary" link @click="changeStatus(row, 'PENDING_PAYMENT')">审核通过</el-button>
          <el-button v-if="row.status === 'PENDING_PAYMENT'" type="success" link @click="changeStatus(row, 'SUCCESS')">标记打款成功</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination class="pager" layout="total, prev, pager, next" :current-page="page" :page-size="pageSize" :total="total" @current-change="handlePageChange" />
  </el-card>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteWithdrawals,
  exportPendingWithdrawalExcel,
  getWithdrawals,
  updateWithdrawalStatus,
  updateWithdrawalStatuses,
  type AdminWithdrawal
} from '@/api/admin';

const records = ref<AdminWithdrawal[]>([]);
const selectedRows = ref<AdminWithdrawal[]>([]);
const loading = ref(false);
const keyword = ref('');
const status = ref('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
let searchTimer: number | undefined;
const pendingReviewIds = computed(() => selectedRows.value.filter((item) => item.status === 'PENDING_REVIEW').map((item) => item.id));
const pendingPaymentIds = computed(() => selectedRows.value.filter((item) => item.status === 'PENDING_PAYMENT').map((item) => item.id));
const selectedIds = computed(() => selectedRows.value.map((item) => item.id));

onMounted(loadData);

watch([keyword, status], () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(() => {
    page.value = 1;
    loadData();
  }, 300);
});

async function loadData() {
  loading.value = true;
  try {
    const result = await getWithdrawals({ page: page.value, pageSize, keyword: keyword.value, status: status.value });
    records.value = result.data.records;
    total.value = result.data.total;
    selectedRows.value = [];
  } finally {
    loading.value = false;
  }
}

function filterPendingPayment() {
  status.value = 'PENDING_PAYMENT';
  page.value = 1;
  loadData();
}

async function batchChangeStatus(nextStatus: string) {
  const ids = nextStatus === 'PENDING_PAYMENT' ? pendingReviewIds.value : pendingPaymentIds.value;
  if (!ids.length) {
    ElMessage.warning('请选择可操作的提现订单');
    return;
  }
  const action = nextStatus === 'PENDING_PAYMENT' ? '审核通过并进入待打款' : '标记为打款成功';
  try {
    await ElMessageBox.confirm(`确定将选中的 ${ids.length} 个提现单${action}？`, '批量更新状态', { type: 'warning' });
  } catch {
    return;
  }
  await updateWithdrawalStatuses(ids, nextStatus);
  ElMessage.success('批量操作已完成');
  if (nextStatus === 'SUCCESS') {
    status.value = '';
    page.value = 1;
  }
  loadData();
}

async function changeStatus(row: AdminWithdrawal, nextStatus: string) {
  const action = nextStatus === 'PENDING_PAYMENT' ? '审核通过并进入待打款' : '标记为打款成功';
  try {
    await ElMessageBox.confirm(`确定将提现单「${row.orderNo}」${action}？`, '更新状态', { type: 'warning' });
  } catch {
    return;
  }
  await updateWithdrawalStatus(row.id, nextStatus);
  ElMessage.success('状态已更新');
  if (nextStatus === 'SUCCESS') {
    status.value = '';
    page.value = 1;
  }
  loadData();
}

async function batchRemove() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请选择要删除的提现订单');
    return;
  }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 个提现单吗？删除后后台列表将不再显示。`, '批量删除提现单', {
      type: 'warning',
      confirmButtonText: '删除',
      confirmButtonClass: 'el-button--danger'
    });
  } catch {
    return;
  }
  await batchDeleteWithdrawals(selectedIds.value);
  ElMessage.success('提现单已删除');
  reloadAfterDelete();
}

function reloadAfterDelete() {
  if (records.value.length <= 1 && page.value > 1) {
    page.value -= 1;
  }
  loadData();
}

async function exportExcel() {
  const blob = await exportPendingWithdrawalExcel();
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `withdrawals-${new Date().toISOString().slice(0, 10)}.xls`;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.URL.revokeObjectURL(url);
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}

function handleSelectionChange(rows: AdminWithdrawal[]) {
  selectedRows.value = rows;
}

function statusText(value: string) {
  const map: Record<string, string> = {
    PENDING_REVIEW: '待审核',
    PENDING_PAYMENT: '待打款',
    SUCCESS: '打款成功'
  };
  return map[value] || value;
}

function statusType(value: string) {
  if (value === 'SUCCESS') return 'success';
  if (value === 'PENDING_PAYMENT') return 'primary';
  return 'warning';
}
</script>
