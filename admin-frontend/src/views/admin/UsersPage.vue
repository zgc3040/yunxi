<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchAdminPlans } from '../../api/adminPlans'
import {
  adjustUserQuota,
  clearUserQuota as clearUserQuotaApi,
  deleteAdminUser,
  fetchAdminUser,
  fetchAdminUsers,
  updateAdminUser,
} from '../../api/adminUsers'
import { resolveApiError } from '../../api/http'

const users = ref([])
const plans = ref([])
const total = ref(0)
const loading = ref(false)
const editDialogVisible = ref(false)
const editingUser = ref(null)
const quotaFormRef = ref(null)
const editFormRef = ref(null)
const page = reactive({ page: 1, pageSize: 20, keyword: '' })
const quotaForm = reactive({ delta: 10000, reason: '' })
const editForm = reactive({
  phone: '',
  nickname: '',
  membershipEnabled: false,
  membershipPlanId: null,
  membershipExpireAt: '',
})
const quotaRules = {
  delta: [{ required: true, message: '请输入调整 token 额度', trigger: 'blur' }],
}
const editRules = {
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
}

let loadGeneration = 0

async function loadUsers() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    const response = await fetchAdminUsers(page)
    if (generation !== loadGeneration) return
    users.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '用户列表加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

async function loadPlans() {
  try {
    const response = await fetchAdminPlans({ page: 1, pageSize: 50, planType: 'MEMBER' })
    plans.value = response.data.items.filter((plan) => plan.enabled)
  } catch (error) {
    ElMessage.error(resolveApiError(error, '套餐列表加载失败'))
  }
}

async function openEditDialog(row) {
  try {
    const response = await fetchAdminUser(row.userId)
    const detail = response.data
    editingUser.value = detail
    editForm.phone = detail.phone || ''
    editForm.nickname = detail.nickname || ''
    editForm.membershipEnabled = Boolean(detail.membershipStatus && detail.membershipStatus !== '非会员')
    editForm.membershipPlanId = detail.membershipPlanId || null
    editForm.membershipExpireAt = detail.membershipExpireAt ? formatExpireDateTime(detail.membershipExpireAt) : ''
    selectedPlanQuota.value = detail.membershipPlanId ? Number((plans.value.find(p => p.id === detail.membershipPlanId))?.quotaTokens || 0) : 0
    quotaForm.delta = detail.remainingQuota || 0
    editDialogVisible.value = true
  } catch (error) {
    ElMessage.error(resolveApiError(error, '用户详情加载失败'))
  }
}

const selectedPlanQuota = ref(0)

function handlePlanChange(planId) {
  if (!planId) {
    editForm.membershipExpireAt = ''
    selectedPlanQuota.value = 0
    return
  }
  const plan = plans.value.find((p) => p.id === planId)
  if (plan) {
    selectedPlanQuota.value = Number(plan.quotaTokens || 0)
    if (plan.validityDays) {
      const expireDate = new Date()
      expireDate.setDate(expireDate.getDate() + plan.validityDays)
      const year = expireDate.getFullYear()
      const month = String(expireDate.getMonth() + 1).padStart(2, '0')
      const day = String(expireDate.getDate()).padStart(2, '0')
      editForm.membershipExpireAt = `${year}-${month}-${day} 23:59:59`
    }
  }
}

async function submitUserEdit() {
  await editFormRef.value?.validate()
  if (!editingUser.value) return
  try {
    await updateAdminUser(editingUser.value.userId, { ...editForm })
    ElMessage.success('用户信息已更新')
    editDialogVisible.value = false
    await loadUsers()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '用户编辑失败'))
  }
}

async function submitQuotaAdjustment() {
  if (!editingUser.value) return
  try {
    await adjustUserQuota(editingUser.value.userId, { ...quotaForm })
    ElMessage.success('额度已调整')
    quotaForm.delta = 10000
    quotaForm.reason = ''
    await loadUsers()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '额度调整失败'))
  }
}

async function clearUserQuota() {
  if (!editingUser.value) return
  const row = editingUser.value
  if (!row.remainingQuota || row.remainingQuota <= 0) {
    ElMessage.info('该用户额度已经为 0')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认清空 ${row.nickname || row.phone} 的剩余 Token 额度吗？`,
      '清空额度',
      {
        confirmButtonText: '确认清空',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    await clearUserQuotaApi(row.userId)
    ElMessage.success('额度已清空')
    await loadUsers()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(resolveApiError(error, '额度清空失败'))
  }
}

async function deleteUser(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除用户 ${row.nickname || row.phone} 吗？此操作不可恢复，将同时清除该用户的额度、订单和会话数据。`,
      '删除用户',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    await deleteAdminUser(row.userId)
    ElMessage.success('用户已删除')
    await loadUsers()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(resolveApiError(error, '用户删除失败'))
  }
}

async function toggleBan(row) {
  const isBanned = Number(row.status) === 0
  const action = isBanned ? '解封' : '封禁'
  try {
    await ElMessageBox.confirm(
      `确认${action}用户 ${row.nickname || row.phone} 吗？`,
      `${action}用户`,
      {
        confirmButtonText: `确认${action}`,
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    const detailResponse = await fetchAdminUser(row.userId)
    const detail = detailResponse.data
    await updateAdminUser(row.userId, { phone: detail.phone, nickname: detail.nickname, status: isBanned ? 1 : 0 })
    ElMessage.success(`用户已${action}`)
    await loadUsers()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(resolveApiError(error, `${action}失败`))
  }
}

function handlePageChange(nextPage) {
  page.page = nextPage
  loadUsers()
}

function handleSearch() {
  page.page = 1
  loadUsers()
}

function formatToken(value) {
  return Number(value || 0).toLocaleString('zh-CN')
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

function formatMembershipExpire(row) {
  if (!row.membershipStatus || row.membershipStatus === '非会员') return '-'
  return row.membershipExpireAt ? formatDateTime(row.membershipExpireAt) : '永久'
}

function formatExpireDateTime(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  const second = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}:${second}`
}

onMounted(async () => {
  await Promise.all([loadUsers(), loadPlans()])
})
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">User Quota</p>
        <h2>用户额度</h2>
      </div>
      <div style="display: flex; gap: 8px; align-items: center">
        <el-input
          v-model="page.keyword"
          placeholder="搜索手机号/昵称"
          clearable
          style="width: 220px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button :loading="loading" @click="loadUsers">刷新</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="users" row-key="userId" empty-text="暂无用户" stripe>
      <el-table-column label="用户" min-width="200">
        <template #default="{ row }">
          <div class="user-cell">
            <strong>{{ row.nickname || '未设置昵称' }}</strong>
            <span class="user-phone">{{ row.phone }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="角色" width="90">
        <template #default="{ row }">
          <el-tag size="small" :type="row.role === 'ADMIN' ? 'danger' : 'info'">{{ row.role === 'ADMIN' ? '管理员' : '用户' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag size="small" :type="Number(row.status ?? 1) === 1 ? 'success' : 'info'">
            {{ Number(row.status ?? 1) === 1 ? '正常' : '封禁' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="会员" width="120">
        <template #default="{ row }">
          <el-tag size="small" :type="row.membershipStatus === '非会员' ? 'info' : 'success'">
            {{ row.membershipStatus || '非会员' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="会员到期" width="120">
        <template #default="{ row }">
          <span class="muted-text">{{ formatMembershipExpire(row) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="Token 用量" min-width="200">
        <template #default="{ row }">
          <div class="quota-cell">
            <div class="quota-info">
              <span class="quota-token">{{ formatToken(row.remainingQuota) }} / {{ formatToken(row.totalQuota) }}</span>
              <span class="quota-percent">{{ row.remainingPercent }}%</span>
            </div>
            <el-progress :percentage="row.remainingPercent" :show-text="false" :stroke-width="6" />
          </div>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="170">
        <template #default="{ row }">
          <span class="muted-text">{{ formatDateTime(row.createdAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
          <el-button link :type="Number(row.status) === 0 ? 'success' : 'warning'" @click="toggleBan(row)">
            {{ Number(row.status) === 0 ? '解封' : '封禁' }}
          </el-button>
          <el-button link type="danger" @click="deleteUser(row)">删除</el-button>
        </template>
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

    <el-dialog v-model="editDialogVisible" width="560px" title="编辑用户">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="96px">
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="editForm.phone" disabled maxlength="30" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="editForm.nickname" maxlength="100" />
        </el-form-item>
        <el-form-item label="会员">
          <el-switch v-model="editForm.membershipEnabled" active-text="会员" inactive-text="非会员" />
        </el-form-item>
        <template v-if="editForm.membershipEnabled">
          <el-form-item label="会员套餐">
            <el-select v-model="editForm.membershipPlanId" placeholder="请选择会员" clearable @change="handlePlanChange">
              <el-option
                v-for="plan in plans"
                :key="plan.id"
                :label="plan.planName"
                :value="plan.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="到期时间">
            <el-date-picker
              v-model="editForm.membershipExpireAt"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择到期时间"
            />
          </el-form-item>
          <el-form-item v-if="selectedPlanQuota > 0" label="套餐额度">
            <el-tag type="success" effect="plain" size="large">
              保存后自动叠加 {{ selectedPlanQuota.toLocaleString() }} Token 到用户额度
            </el-tag>
          </el-form-item>
        </template>
      </el-form>

      <el-divider style="margin: 16px 0 12px" />
      <el-form ref="quotaFormRef" :model="quotaForm" :rules="quotaRules" label-width="96px" style="margin-top: 12px">
        <el-form-item label="调整Token" prop="delta">
          <el-input-number v-model="quotaForm.delta" :min="-100000000" :max="100000000" :step="1000" />
          <el-button type="primary" style="margin-left: 12px" @click="submitQuotaAdjustment">确认调整</el-button>
          <el-button type="danger" style="margin-left: 12px" :disabled="!editingUser || editingUser.remainingQuota <= 0" @click="clearUserQuota">
            清空额度
          </el-button>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitUserEdit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>
