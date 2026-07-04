<template>
  <el-card>
    <template #header>
      <div class="toolbar">
        <div>
          <el-input v-model="query.keyword" clearable placeholder="搜索内容/联系方式/用户" @keyup.enter="loadData" />
          <el-select v-model="query.status" clearable placeholder="处理状态">
            <el-option label="待处理" value="PENDING" />
            <el-option label="已处理" value="HANDLED" />
          </el-select>
          <el-button type="primary" @click="loadData">查询</el-button>
        </div>
        <el-button type="danger" :disabled="selectedIds.length === 0" @click="batchDelete">批量删除</el-button>
      </div>
    </template>

    <el-table :data="records" border @selection-change="onSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column label="ID" width="80">
        <template #default="{ $index }">{{ (query.page - 1) * query.pageSize + $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="username" label="用户" width="130" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ typeLabel(row.feedbackType) }}</template>
      </el-table-column>
      <el-table-column prop="content" label="反馈内容" min-width="260" show-overflow-tooltip />
      <el-table-column prop="contact" label="联系方式" width="180" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'HANDLED' ? 'success' : 'warning'">
            {{ row.status === 'HANDLED' ? '已处理' : '待处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :type="row.status === 'HANDLED' ? 'warning' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 'HANDLED' ? '设为待处理' : '标记处理' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.pageSize"
      class="pager"
      background
      layout="total, sizes, prev, pager, next"
      :total="total"
      @current-change="loadData"
      @size-change="loadData"
    />
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  batchDeleteFeedback,
  getFeedback,
  updateFeedbackStatus,
  type AdminFeedback
} from '@/api/admin';
import { formatDateTime } from '@/utils/date';

const records = ref<AdminFeedback[]>([]);
const total = ref(0);
const selectedIds = ref<number[]>([]);
const query = reactive({ page: 1, pageSize: 10, keyword: '', status: '' });

onMounted(loadData);

async function loadData() {
  const result = await getFeedback(query);
  records.value = result.data.records;
  total.value = result.data.total;
}

function onSelectionChange(rows: AdminFeedback[]) {
  selectedIds.value = rows.map((row) => row.id);
}

async function toggleStatus(row: AdminFeedback) {
  await updateFeedbackStatus(row.id, row.status === 'HANDLED' ? 'PENDING' : 'HANDLED');
  ElMessage.success('状态已更新');
  await loadData();
}

async function batchDelete() {
  await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 条反馈？`, '提示', { type: 'warning' });
  await batchDeleteFeedback(selectedIds.value);
  ElMessage.success('已删除');
  selectedIds.value = [];
  await loadData();
}

function typeLabel(type: string) {
  const map: Record<string, string> = {
    FAULT: '故障',
    SUGGESTION: '建议',
    COMPLAINT: '投诉',
    CONSULT: '咨询'
  };
  return map[type] || type;
}
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.toolbar > div {
  display: flex;
  gap: 10px;
}

.toolbar .el-input {
  width: 240px;
}

.toolbar .el-select {
  width: 140px;
}

.pager {
  margin-top: 18px;
  justify-content: flex-end;
}
</style>
