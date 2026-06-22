<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearErrorLogs, fetchErrorLogs } from '../../api/adminErrorLogs'
import { resolveApiError } from '../../api/http'

const logs = ref([])
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20
const searchKeyword = ref('')
const filterSource = ref('')

let loadGeneration = 0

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
    await loadLogs()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '清空失败'))
    }
  }
}

function formatTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

onMounted(loadLogs)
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

    <div class="search-bar">
      <el-select v-model="filterSource" placeholder="来源" clearable style="width: 120px" @change="onSearch">
        <el-option label="前端" value="frontend" />
        <el-option label="后端" value="backend" />
        <el-option label="AI" value="ai" />
      </el-select>
      <el-input
        v-model="searchKeyword"
        placeholder="搜索错误信息..."
        clearable
        style="width: 280px; margin-left: 8px"
        @keyup.enter="onSearch"
        @clear="onSearch"
      >
        <template #append>
          <el-button @click="onSearch">搜索</el-button>
        </template>
      </el-input>
    </div>

    <el-table v-loading="loading" :data="logs" row-key="id" empty-text="暂无错误日志" style="margin-top: 12px">
      <el-table-column prop="id" label="ID" width="70" />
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
      <el-table-column label="时间" width="170">
        <template #default="{ row }">
          {{ formatTime(row.createdAt) }}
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
  </section>
</template>