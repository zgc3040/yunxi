<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteQuotaDeductLogs, fetchQuotaDeductLogs } from '../../api/adminUsers'
import { resolveApiError } from '../../api/http'

const logs = ref([])
const total = ref(0)
const loading = ref(false)
const selectedRows = ref([])
const page = reactive({ page: 1, pageSize: 20 })

const hasSelection = computed(() => selectedRows.value.length > 0)

let loadGeneration = 0

async function loadLogs() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const response = await fetchQuotaDeductLogs(page)
    if (generation !== loadGeneration) return
    logs.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '额度扣减日志加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

function handleSelectionChange(rows) {
  selectedRows.value = rows
}

function handlePageChange(nextPage) {
  page.page = nextPage
  selectedRows.value = []
  loadLogs()
}

function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}`
}

async function batchRemove() {
  if (!hasSelection.value) return
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${selectedRows.value.length} 条扣减日志吗？删除后不可恢复。`,
      '批量删除',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
    const ids = selectedRows.value.map((row) => row.id)
    await deleteQuotaDeductLogs(ids)
    ElMessage.success(`已删除 ${ids.length} 条扣减日志`)
    selectedRows.value = []
    await loadLogs()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '批量删除失败'))
    }
  }
}

onMounted(loadLogs)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Deduct Logs</p>
        <h2>额度扣减日志</h2>
      </div>
      <div class="table-header-actions">
        <el-button type="danger" :disabled="!hasSelection" @click="batchRemove">
          批量删除 ({{ selectedRows.length }})
        </el-button>
        <el-button :loading="loading" @click="loadLogs">刷新扣减</el-button>
      </div>
    </div>
    <el-table
      v-loading="loading"
      :data="logs"
      row-key="id"
      empty-text="暂无额度扣减日志"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="48" />
      <el-table-column prop="eventId" label="事件 ID" min-width="180" />
      <el-table-column prop="wechatOpenid" label="微信用户" min-width="160" />
      <el-table-column prop="userId" label="用户 ID" width="100" />
      <el-table-column prop="roleId" label="角色 ID" width="100" />
      <el-table-column prop="deductCount" label="扣减" width="90" />
      <el-table-column prop="beforeQuota" label="扣前" width="90" />
      <el-table-column prop="afterQuota" label="扣后" width="90" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="failReason" label="失败原因" min-width="160" />
      <el-table-column label="时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination
      class="admin-pagination"
      layout="prev, pager, next, total"
      :page-size="page.pageSize"
      :current-page="page.page"
      :total="total"
      @current-change="handlePageChange"
    />
  </section>
</template>
