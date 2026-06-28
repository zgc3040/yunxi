<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchQuotaAdjustLogs, fetchQuotaAdjustLogStats, deleteQuotaAdjustLogs } from '../../api/adminUsers'
import { resolveApiError } from '../../api/http'

const logs = ref([])
const total = ref(0)
const loading = ref(false)
const selectedRows = ref([])
const page = reactive({ page: 1, pageSize: 20 })
const stats = ref({ todayCount: 0, todayDelta: 0, totalCount: 0, totalDelta: 0 })

const filters = reactive({
  keyword: '',
  startDate: '',
  endDate: '',
})

const hasSelection = computed(() => selectedRows.value.length > 0)

let loadGeneration = 0

async function loadLogs() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const params = { ...page }
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.startDate) params.startDate = filters.startDate
    if (filters.endDate) params.endDate = filters.endDate
    const response = await fetchQuotaAdjustLogs(params)
    if (generation !== loadGeneration) return
    logs.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '额度调整日志加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

async function loadStats() {
  try {
    const response = await fetchQuotaAdjustLogStats()
    stats.value = response.data
  } catch {}
}

function handleSearch() {
  page.page = 1
  loadLogs()
}

function handleReset() {
  filters.keyword = ''
  filters.startDate = ''
  filters.endDate = ''
  page.page = 1
  loadLogs()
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
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  const sec = String(date.getSeconds()).padStart(2, '0')
  return `${month}-${day} ${hour}:${minute}:${sec}`
}

function maskPhone(phone) {
  if (!phone) return '-'
  if (phone.length < 7) return phone
  return phone.substring(0, 3) + '****' + phone.substring(phone.length - 4)
}

async function batchRemove() {
  if (!hasSelection.value) return
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${selectedRows.value.length} 条调整日志吗？删除后不可恢复。`,
      '批量删除',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
    const ids = selectedRows.value.map((row) => row.id)
    await deleteQuotaAdjustLogs(ids)
    ElMessage.success(`已删除 ${ids.length} 条调整日志`)
    selectedRows.value = []
    await Promise.all([loadLogs(), loadStats()])
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '批量删除失败'))
    }
  }
}

function goToUser(userId) {
  window.location.hash = '#/users'
}

onMounted(() => {
  loadLogs()
  loadStats()
})
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Quota Logs</p>
        <h2>额度调整日志</h2>
      </div>
      <div class="table-header-actions">
        <el-button type="danger" :disabled="!hasSelection" @click="batchRemove">
          批量删除 ({{ selectedRows.length }})
        </el-button>
        <el-button :loading="loading" @click="() => { loadLogs(); loadStats() }">刷新</el-button>
      </div>
    </div>

    <!-- 统计面板 -->
    <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-bottom: 16px;">
      <div class="stat-card">
        <div class="stat-label">今日调整次数</div>
        <div class="stat-value">{{ stats.todayCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日额度变化</div>
        <div class="stat-value" :style="{ color: stats.todayDelta >= 0 ? '#67c23a' : '#f56c6c' }">
          {{ stats.todayDelta >= 0 ? '+' : '' }}{{ stats.todayDelta }}
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-label">历史调整次数</div>
        <div class="stat-value">{{ stats.totalCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">历史额度变化</div>
        <div class="stat-value" :style="{ color: stats.totalDelta >= 0 ? '#67c23a' : '#f56c6c' }">
          {{ stats.totalDelta >= 0 ? '+' : '' }}{{ stats.totalDelta }}
        </div>
      </div>
    </div>

    <!-- 搜索筛选 -->
    <div style="display: flex; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; align-items: center;">
      <el-input v-model="filters.keyword" placeholder="搜索手机号/昵称/原因" clearable style="width: 220px"
        @keyup.enter="handleSearch" @clear="handleReset" />
      <el-date-picker v-model="filters.startDate" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width: 150px" />
      <el-date-picker v-model="filters.endDate" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 150px" />
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="logs"
      row-key="id"
      empty-text="暂无额度调整日志"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="48" />
      <el-table-column label="用户" min-width="160">
        <template #default="{ row }">
          <div style="line-height: 1.4;">
            <div style="font-weight: 500; color: #303133;">{{ maskPhone(row.userPhone) }}</div>
            <div style="font-size: 11px; color: #909399;">ID: {{ row.userId }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作人" min-width="120">
        <template #default="{ row }">
          <span>{{ maskPhone(row.operatorPhone) }}</span>
          <span v-if="row.operatorId === 0" style="color: #909399; font-size: 12px;">系统</span>
        </template>
      </el-table-column>
      <el-table-column label="变化" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.delta > 0 ? 'success' : 'danger'" size="small">
            {{ row.delta > 0 ? `+${row.delta}` : row.delta }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="调整前 → 调整后" width="150" align="center">
        <template #default="{ row }">
          <span style="color: #909399;">{{ row.beforeQuota }}</span>
          <span style="margin: 0 4px; color: #c0c4cc;">→</span>
          <span style="font-weight: 500;">{{ row.afterQuota }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip />
      <el-table-column label="时间" width="140">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>

    <div v-if="total > page.pageSize" style="display: flex; justify-content: flex-end; margin-top: 16px;">
      <el-pagination
        layout="prev, pager, next, total"
        :page-size="page.pageSize"
        :current-page="page.page"
        :total="total"
        @current-change="handlePageChange"
      />
    </div>
  </section>
</template>

<style scoped>
.stat-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 16px;
}
.stat-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}
.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}
</style>
