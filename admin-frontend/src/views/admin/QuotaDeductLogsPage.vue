<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteQuotaDeductLogs, fetchQuotaDeductLogs, fetchQuotaDeductLogStats } from '../../api/adminUsers'
import { resolveApiError } from '../../api/http'

const logs = ref([])
const total = ref(0)
const loading = ref(false)
const selectedRows = ref([])
const page = reactive({ page: 1, pageSize: 20 })
const stats = ref({ todayCount: 0, todayDeductTotal: 0, totalCount: 0, totalDeductTotal: 0, todayFailCount: 0 })

const filters = reactive({
  keyword: '',
  status: '',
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
    if (filters.status) params.status = filters.status
    if (filters.startDate) params.startDate = filters.startDate
    if (filters.endDate) params.endDate = filters.endDate
    const response = await fetchQuotaDeductLogs(params)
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

async function loadStats() {
  try {
    const response = await fetchQuotaDeductLogStats()
    stats.value = response.data
  } catch {}
}

function handleSearch() {
  page.page = 1
  loadLogs()
}

function handleReset() {
  filters.keyword = ''
  filters.status = ''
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

function truncateOpenid(openid) {
  if (!openid) return '-'
  if (openid.length <= 20) return openid
  return openid.substring(0, 10) + '...' + openid.substring(openid.length - 6)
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
    await Promise.all([loadLogs(), loadStats()])
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '批量删除失败'))
    }
  }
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
        <p class="eyebrow">Deduct Logs</p>
        <h2>额度扣减日志</h2>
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
        <div class="stat-label">今日扣减次数</div>
        <div class="stat-value">{{ stats.todayCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日扣减总量</div>
        <div class="stat-value">{{ stats.todayDeductTotal }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">历史扣减次数</div>
        <div class="stat-value">{{ stats.totalCount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">历史扣减总量</div>
        <div class="stat-value">{{ stats.totalDeductTotal }}</div>
      </div>
    </div>

    <!-- 搜索筛选 -->
    <div style="display: flex; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; align-items: center;">
      <el-input v-model="filters.keyword" placeholder="搜索微信openid/失败原因" clearable style="width: 220px"
        @keyup.enter="handleSearch" @clear="handleReset" />
      <el-select v-model="filters.status" placeholder="状态" clearable style="width: 120px;">
        <el-option label="成功" value="SUCCESS" />
        <el-option label="失败" value="FAILED" />
      </el-select>
      <el-date-picker v-model="filters.startDate" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width: 150px" />
      <el-date-picker v-model="filters.endDate" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width: 150px" />
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="logs"
      row-key="id"
      empty-text="暂无额度扣减日志"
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
      <el-table-column label="微信用户" min-width="180">
        <template #default="{ row }">
          <el-tooltip :content="row.wechatOpenid" placement="top" :disabled="!row.wechatOpenid || row.wechatOpenid.length <= 20">
            <span style="font-size: 13px; color: #606266;">{{ truncateOpenid(row.wechatOpenid) }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column prop="deductCount" label="扣减" width="90" align="center" />
      <el-table-column label="扣前 → 扣后" width="150" align="center">
        <template #default="{ row }">
          <span style="color: #909399;">{{ row.beforeQuota }}</span>
          <span style="margin: 0 4px; color: #c0c4cc;">→</span>
          <span style="font-weight: 500;">{{ row.afterQuota }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" size="small">
            {{ row.status === 'SUCCESS' ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="失败原因" min-width="160">
        <template #default="{ row }">
          <span v-if="row.status !== 'SUCCESS'" style="color: #f56c6c; font-size: 12px;">{{ row.failReason }}</span>
          <span v-else style="color: #c0c4cc;">-</span>
        </template>
      </el-table-column>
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
