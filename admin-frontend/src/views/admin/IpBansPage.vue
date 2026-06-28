<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchIpBans, searchIpBans, fetchIpBanStats, banIp, unbanIp, deleteIpBan } from '../../api/adminIpBans'
import { resolveApiError } from '../../api/http'

const bans = ref([])
const total = ref(0)
const loading = ref(false)
const stats = ref({ totalBans: 0, activeBans: 0 })
const keyword = ref('')
const page = reactive({ page: 1, pageSize: 20 })
const banDialogVisible = ref(false)
const banForm = reactive({ ip: '', reason: '' })

let loadGeneration = 0

async function loadBans() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const params = { ...page }
    if (keyword.value.trim()) {
      params.keyword = keyword.value.trim()
    }
    const response = await fetchIpBans(params)
    if (generation !== loadGeneration) return
    bans.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '封禁列表加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

async function loadStats() {
  try {
    const response = await fetchIpBanStats()
    stats.value = response.data
  } catch {}
}

function handleSearch() {
  page.page = 1
  loadBans()
}

function handleReset() {
  keyword.value = ''
  page.page = 1
  loadBans()
}

function handlePageChange(nextPage) {
  page.page = nextPage
  loadBans()
}

function openBanDialog() {
  banForm.ip = ''
  banForm.reason = ''
  banDialogVisible.value = true
}

async function handleBan() {
  if (!banForm.ip.trim()) {
    ElMessage.warning('请输入 IP 地址')
    return
  }
  try {
    await banIp(banForm.ip.trim(), banForm.reason || '管理员手动封禁')
    ElMessage.success('封禁成功')
    banDialogVisible.value = false
    await Promise.all([loadBans(), loadStats()])
  } catch (error) {
    ElMessage.error(resolveApiError(error, '封禁失败'))
  }
}

async function handleUnban(row) {
  try {
    await ElMessageBox.confirm(`确认解封 IP「${row.ip}」吗？`, '解封确认', {
      confirmButtonText: '确认解封',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await unbanIp(row.ip)
    ElMessage.success('解封成功')
    await Promise.all([loadBans(), loadStats()])
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '解封失败'))
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除 IP「${row.ip}」的封禁记录吗？此操作不可恢复。`, '删除确认', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteIpBan(row.id)
    ElMessage.success('删除成功')
    await Promise.all([loadBans(), loadStats()])
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

function formatExpiry(expiresAt) {
  if (!expiresAt) return '永久'
  const d = new Date(expiresAt)
  if (d < new Date()) return '已过期'
  return d.toLocaleString('zh-CN')
}

function formatType(banType) {
  return banType === 'AUTO' ? '自动' : '手动'
}

function statusType(status) {
  if (status === 'ACTIVE') return 'danger'
  if (status === 'UNBANNED') return 'success'
  return 'info'
}

function statusLabel(status) {
  if (status === 'ACTIVE') return '封禁中'
  if (status === 'UNBANNED') return '已解封'
  return '已过期'
}

onMounted(() => {
  loadBans()
  loadStats()
})
</script>

<template>
  <div class="page-container">
    <div class="page-header">
      <h2>IP 封禁管理</h2>
      <div class="header-stats">
        <el-tag type="danger">封禁中: {{ stats.activeBans }}</el-tag>
        <el-tag>历史记录: {{ stats.totalBans }}</el-tag>
      </div>
    </div>

    <div class="page-toolbar">
      <div class="toolbar-left">
        <el-input v-model="keyword" placeholder="搜索 IP 地址" clearable style="width: 220px"
          @keyup.enter="handleSearch" @clear="handleReset" />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
      <el-button type="danger" @click="openBanDialog">手动封禁</el-button>
    </div>

    <el-table v-loading="loading" :data="bans" stripe style="width: 100%">
      <el-table-column prop="ip" label="IP 地址" width="160" />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="row.ban_type === 'AUTO' ? 'warning' : 'danger'" size="small">
            {{ formatType(row.ban_type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="封禁原因" min-width="200" show-overflow-tooltip />
      <el-table-column prop="ban_count" label="累计次数" width="100" align="center" />
      <el-table-column label="封禁截止" width="180">
        <template #default="{ row }">
          {{ formatExpiry(row.expires_at) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="created_by" label="操作人" width="100" />
      <el-table-column label="封禁时间" width="170">
        <template #default="{ row }">
          {{ row.created_at ? new Date(row.created_at).toLocaleString('zh-CN') : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'ACTIVE'" type="primary" link size="small" @click="handleUnban(row)">
            解封
          </el-button>
          <el-button type="danger" link size="small" @click="handleDelete(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="total > page.pageSize" class="page-pagination">
      <el-pagination
        :current-page="page.page"
        :page-size="page.pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="handlePageChange"
      />
    </div>

    <!-- 手动封禁弹窗 -->
    <el-dialog v-model="banDialogVisible" title="手动封禁 IP" width="420px" :show-close="false" align-center>
      <el-form label-width="80px">
        <el-form-item label="IP 地址">
          <el-input v-model="banForm.ip" placeholder="请输入 IP 地址" />
        </el-form-item>
        <el-form-item label="封禁原因">
          <el-input v-model="banForm.reason" placeholder="请输入原因（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="banDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="handleBan">确认封禁</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-container {
  padding: 20px;
}
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}
.page-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}
.header-stats {
  display: flex;
  gap: 8px;
}
.page-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.toolbar-left {
  display: flex;
  gap: 8px;
  align-items: center;
}
.page-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.text-muted {
  color: #aaa;
}
</style>
