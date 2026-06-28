<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteAdminOrders, fetchAdminOrders, clearPendingOrders } from '../../api/adminOrders'
import { resolveApiError } from '../../api/http'

const orders = ref([])
const total = ref(0)
const loading = ref(false)
const selectedRows = ref([])
const keyword = ref('')
const statusFilter = ref('')
const dateRange = ref([])
const page = reactive({ page: 1, pageSize: 20 })

const hasSelection = computed(() => selectedRows.value.length > 0)

let loadGeneration = 0

async function loadOrders() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const params = { ...page }
    if (keyword.value.trim()) {
      params.keyword = keyword.value.trim()
    }
    if (statusFilter.value) params.status = statusFilter.value
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const response = await fetchAdminOrders(params)
    if (generation !== loadGeneration) return
    orders.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '订单列表加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

function handleSearch() {
  page.page = 1
  selectedRows.value = []
  loadOrders()
}

function handleReset() {
  keyword.value = ''
  statusFilter.value = ''
  dateRange.value = []
  page.page = 1
  selectedRows.value = []
  loadOrders()
}

function handleSelectionChange(rows) {
  selectedRows.value = rows
}

function handlePageChange(nextPage) {
  page.page = nextPage
  selectedRows.value = []
  loadOrders()
}

function formatAmount(amount) {
  return Number(amount || 0).toFixed(2)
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
      `确认从后台列表隐藏选中的 ${selectedRows.value.length} 条订单吗？会员权益不会受影响。`,
      '隐藏订单',
      { confirmButtonText: '隐藏', cancelButtonText: '取消', type: 'warning' },
    )
    const ids = selectedRows.value.map((row) => row.id)
    await deleteAdminOrders(ids)
    ElMessage.success(`已隐藏 ${ids.length} 条订单`)
    selectedRows.value = []
    await loadOrders()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '批量删除失败'))
    }
  }
}

onMounted(loadOrders)

async function clearAllPending() {
  try {
    await ElMessageBox.confirm(
      '确认清除所有待支付订单吗？此操作不可恢复。',
      '清除待支付订单',
      { confirmButtonText: '清除', cancelButtonText: '取消', type: 'warning' },
    )
    const res = await clearPendingOrders()
    ElMessage.success(`已清除 ${res.data.deleted} 条待支付订单`)
    selectedRows.value = []
    await loadOrders()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '清除失败'))
    }
  }
}
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Orders</p>
        <h2>订单管理</h2>
      </div>
      <div class="table-header-actions">
        <el-select v-model="statusFilter" placeholder="支付状态" clearable style="width: 120px">
          <el-option label="全部" value="" />
          <el-option label="已支付" value="PAID" />
          <el-option label="待支付" value="PENDING" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="margin-left: 8px; width: 260px"
        />
        <el-input
          v-model="keyword"
          placeholder="搜索手机号 / 订单号"
          clearable
          style="width: 240px; margin-left: 8px"
          @clear="handleReset"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <span style="color: #909399">🔍</span>
          </template>
        </el-input>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="danger" :disabled="!hasSelection" @click="batchRemove">
          批量隐藏 ({{ selectedRows.length }})
        </el-button>
        <el-button type="warning" @click="clearAllPending">清除待支付</el-button>
        <el-button :loading="loading" @click="loadOrders">刷新</el-button>
      </div>
    </div>

    <el-table
      v-loading="loading"
      :data="orders"
      row-key="id"
      empty-text="暂无订单"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="48" />
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="orderNo" label="订单号" min-width="180">
        <template #default="{ row }">{{ row.orderNo || '-' }}</template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="140">
        <template #default="{ row }">{{ row.phone || '-' }}</template>
      </el-table-column>
      <el-table-column prop="packageType" label="套餐" width="120" />
      <el-table-column label="金额" width="100">
        <template #default="{ row }">¥{{ formatAmount(row.amount) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.payStatus === 'PAID' ? 'success' : 'warning'">
            {{ row.payStatus === 'PAID' ? '已支付' : '待支付' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="payMethod" label="支付方式" width="110">
        <template #default="{ row }">{{ row.payMethod || '-' }}</template>
      </el-table-column>
      <el-table-column prop="transactionId" label="第三方流水号" min-width="180">
        <template #default="{ row }">{{ row.transactionId || '-' }}</template>
      </el-table-column>
      <el-table-column label="创建时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="支付时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.payTime) }}</template>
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
