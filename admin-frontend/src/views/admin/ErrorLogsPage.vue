<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearErrorLogs, fetchErrorLogs, fetchErrorLogStats } from '../../api/adminErrorLogs'
import { resolveApiError } from '../../api/http'

const logs = ref([])
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20
const searchKeyword = ref('')
const filterSource = ref('')
const dateRange = ref([])
const stats = ref({ todayCount: 0, totalCount: 0, frontendCount: 0, backendCount: 0, aiCount: 0 })
const detailDialogVisible = ref(false)
const detailLog = ref(null)

let loadGeneration = 0

async function loadStats() {
  try {
    const res = await fetchErrorLogStats()
    stats.value = res.data
  } catch (_) {}
}

async function loadLogs() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const params = {
      offset: (currentPage.value - 1) * pageSize,
      limit: pageSize,
    }
    if (searchKeyword.value) params.keyword = searchKeyword.value
    if (filterSource.value) params.source = filterSource.value
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const response = await fetchErrorLogs(params)
    if (generation !== loadGeneration) return
    logs.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

function onSearch() {
  currentPage.value = 1
  loadLogs()
}

function onReset() {
  searchKeyword.value = ''
  filterSource.value = ''
  dateRange.value = []
  currentPage.value = 1
  loadLogs()
}

function onPageChange(page) {
  currentPage.value = page
  loadLogs()
}

async function handleClear() {
  try {
    await ElMessageBox.confirm('确认清空所有错误日志吗？', '清空日志', {
      confirmButtonText: '清空',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await clearErrorLogs()
    ElMessage.success('日志已清空')
    loadStats()
    await loadLogs()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '清空失败'))
    }
  }
}

function openDetail(row) {
  detailLog.value = row
  detailDialogVisible.value = true
}

function formatTime(dateStr) {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(() => {
  loadStats()
  loadLogs()
})
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Error Logs</p>
        <h2>错误日志</h2>
      </div>
      <div class="admin-actions">
        <el-button :loading="loading" @click="loadLogs">刷新</el-button>
        <el-button type="danger" @click="handleClear">清空日志</el-button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-row">
      <div class="stat-card stat-blue">
        <div class="stat-value">{{ stats.totalCount }}</div>
        <div class="stat-label">总错误数</div>
      </div>
      <div class="stat-card stat-green">
        <div class="stat-value">{{ stats.todayCount }}</div>
        <div class="stat-label">今日错误</div>
      </div>
      <div class="stat-card stat-cyan">
        <div class="stat-value">{{ stats.frontendCount }}</div>
        <div class="stat-label">前端错误</div>
      </div>
      <div class="stat-card stat-orange">
        <div class="stat-value">{{ stats.backendCount }}</div>
        <div class="stat-label">后端错误</div>
      </div>
      <div class="stat-card stat-red">
        <div class="stat-value">{{ stats.aiCount }}</div>
        <div class="stat-label">AI 错误</div>
      </div>
    </div>

    <!-- 搜索栏 -->
    <div class="search-bar">
      <el-select v-model="filterSource" placeholder="来源" clearable style="width: 120px">
        <el-option label="全部" value="" />
        <el-option label="前端" value="frontend" />
        <el-option label="后端" value="backend" />
        <el-option label="AI" value="ai" />
      </el-select>
      <el-input
        v-model="searchKeyword"
        placeholder="搜索错误信息..."
        clearable
        style="width: 240px; margin-left: 8px"
        @keyup.enter="onSearch"
      />
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        value-format="YYYY-MM-DD"
        style="margin-left: 8px; width: 260px"
      />
      <el-button type="primary" style="margin-left: 8px" @click="onSearch">搜索</el-button>
      <el-button @click="onReset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="logs" row-key="id" empty-text="暂无错误日志" style="margin-top: 12px">
      <el-table-column label="来源" width="80">
        <template #default="{ row }">
          <el-tag :type="row.source === 'backend' ? 'warning' : row.source === 'ai' ? 'danger' : 'info'" size="small">
            {{ row.source === 'backend' ? '后端' : row.source === 'ai' ? 'AI' : '前端' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="errorType" label="错误类型" width="160" show-overflow-tooltip />
      <el-table-column prop="message" label="错误信息" min-width="280" show-overflow-tooltip />
      <el-table-column prop="requestUrl" label="请求地址" width="220" show-overflow-tooltip />
      <el-table-column label="时间" width="130">
        <template #default="{ row }">
          {{ formatTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > pageSize"
      style="margin-top: 16px; justify-content: flex-end"
      background
      layout="total, prev, pager, next"
      :total="total"
      :page-size="pageSize"
      :current-page="currentPage"
      @current-change="onPageChange"
    />

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailDialogVisible" title="错误日志详情" width="640px" destroy-on-close>
      <template v-if="detailLog">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="来源">
            <el-tag :type="detailLog.source === 'backend' ? 'warning' : detailLog.source === 'ai' ? 'danger' : 'info'" size="small">
              {{ detailLog.source === 'backend' ? '后端' : detailLog.source === 'ai' ? 'AI' : '前端' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="错误类型">{{ detailLog.errorType || '-' }}</el-descriptions-item>
          <el-descriptions-item label="请求地址" :span="2">{{ detailLog.requestUrl || '-' }}</el-descriptions-item>
          <el-descriptions-item label="时间">{{ formatTime(detailLog.createdAt) }}</el-descriptions-item>
        </el-descriptions>
        <div style="margin-top: 16px">
          <div style="font-weight: 600; margin-bottom: 6px">错误信息</div>
          <el-input type="textarea" :model-value="detailLog.message" :autosize="{ minRows: 2, maxRows: 8 }" readonly />
        </div>
        <div v-if="detailLog.stackTrace" style="margin-top: 16px">
          <div style="font-weight: 600; margin-bottom: 6px">堆栈信息</div>
          <el-input type="textarea" :model-value="detailLog.stackTrace" :autosize="{ minRows: 4, maxRows: 16 }" readonly style="font-family: monospace" />
        </div>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.stats-row {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}
.stat-card {
  flex: 1;
  padding: 14px 16px;
  border-radius: 8px;
  background: var(--el-bg-color, #fff);
  border-left: 4px solid;
}
.stat-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
}
.stat-label {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
  margin-top: 4px;
}
.stat-blue { border-left-color: var(--el-color-primary, #409eff); }
.stat-green { border-left-color: var(--el-color-success, #67c23a); }
.stat-cyan { border-left-color: #00b8d4; }
.stat-orange { border-left-color: var(--el-color-warning, #e6a23c); }
.stat-red { border-left-color: var(--el-color-danger, #f56c6c); }
</style>
