<template>
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>生成记录</span>
        <div class="toolbar">
          <el-select v-model="status" clearable placeholder="状态" style="width: 140px" @change="reload">
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAILED" />
            <el-option label="处理中" value="PENDING" />
          </el-select>
          <el-input v-model="keyword" clearable placeholder="搜索用户/工具名称/标题" style="width: 260px" @keyup.enter="loadData" />
          <el-button :disabled="!selectedIds.length" type="danger" plain @click="batchRemove">批量删除</el-button>
        </div>
      </div>
    </template>

    <el-table :data="records" v-loading="loading" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column label="ID" width="80">
        <template #default="{ $index }">{{ (page - 1) * pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="username" label="用户" width="140" />
      <el-table-column label="工具" min-width="180">
        <template #default="{ row }">{{ row.toolName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="180" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="tokenUsage" label="Token" width="100" />
      <el-table-column label="创建时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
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
import { batchDeleteGenerations, getGenerations, type AdminGeneration } from '@/api/admin';
import { formatDateTime } from '@/utils/date';

const records = ref<AdminGeneration[]>([]);
const selectedIds = ref<number[]>([]);
const loading = ref(false);
const keyword = ref('');
const status = ref('');
const page = ref(1);
const pageSize = 10;
const total = ref(0);
let searchTimer: number | undefined;

onMounted(loadData);

watch(keyword, () => {
  window.clearTimeout(searchTimer);
  searchTimer = window.setTimeout(reload, 300);
});

function reload() {
  page.value = 1;
  loadData();
}

async function loadData() {
  loading.value = true;
  try {
    const result = await getGenerations({
      page: page.value,
      pageSize,
      keyword: keyword.value,
      status: status.value
    });
    records.value = result.data.records;
    total.value = result.data.total;
    selectedIds.value = [];
  } finally {
    loading.value = false;
  }
}

function handlePageChange(value: number) {
  page.value = value;
  loadData();
}

function handleSelectionChange(rows: AdminGeneration[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function batchRemove() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 条生成记录？`, '批量删除', { type: 'warning' });
  await batchDeleteGenerations(selectedIds.value);
  ElMessage.success('生成记录已删除');
  loadData();
}

function statusText(value: string) {
  if (value === 'SUCCESS') {
    return '成功';
  }
  if (value === 'FAILED') {
    return '失败';
  }
  return '处理中';
}

function statusType(value: string) {
  if (value === 'SUCCESS') {
    return 'success';
  }
  if (value === 'FAILED') {
    return 'danger';
  }
  return 'warning';
}
</script>
