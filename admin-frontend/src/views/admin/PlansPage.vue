<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAdminPlan,
  deleteAdminPlan,
  fetchAdminPlans,
  updateAdminPlan,
  updateAdminPlanStatus,
} from '../../api/adminPlans'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const savingTrial = ref(false)
const savingInviteReward = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const selectedRows = ref([])
const activeType = 'MEMBER'
const plans = ref([])
const total = ref(0)
const page = reactive({ page: 1, pageSize: 20, keyword: '' })
const trialQuota = ref(100000)
const inviteReward = reactive({
  inviteRewardEnabled: true,
  inviteRewardThreshold: 5,
  inviteRewardDays: 30,
  inviteBindHint: '填写邀请码仅在注册三天内有效',
  inviteCodeValidDays: 3,
})
const monthlyRefresh = reactive({
  monthlyQuotaRefreshEnabled: false,
  monthlyQuotaRefreshAmount: 50000,
})
const savingMonthlyRefresh = ref(false)
const formRef = ref(null)
const form = reactive({
  planType: 'MEMBER',
  planName: '',
  description: '',
  price: 0,
  originalPrice: 0,
  validityDays: 30,
  quotaTokens: 0,
  leftLabel: '',
  rightLabel: '',
  sortOrder: 0,
  enabled: true,
  allowedFeatures: ['text'],
  contextTurns: null,
})
const rules = {
  planName: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }],
  validityDays: [{ required: true, message: '请输入有效期', trigger: 'blur' }],
}

const hasSelection = computed(() => selectedRows.value.length > 0)

async function loadTrialQuota() {
  const response = await fetchPlatformConfigs('membership')
  const item = response.data.find((config) => config.configKey === 'freeTrialQuota')
  trialQuota.value = Number(item?.configValue || 100000)
  const enabledItem = response.data.find((config) => config.configKey === 'inviteRewardEnabled')
  inviteReward.inviteRewardEnabled = enabledItem ? enabledItem.configValue === '1' || enabledItem.configValue === 'true' : true
  const thresholdItem = response.data.find((config) => config.configKey === 'inviteRewardThreshold')
  inviteReward.inviteRewardThreshold = Number(thresholdItem?.configValue || 5)
  const daysItem = response.data.find((config) => config.configKey === 'inviteRewardDays')
  inviteReward.inviteRewardDays = Number(daysItem?.configValue || 30)
  const hintItem = response.data.find((config) => config.configKey === 'inviteBindHint')
  inviteReward.inviteBindHint = hintItem?.configValue || '填写邀请码仅在注册三天内有效'
  const validDaysItem = response.data.find((config) => config.configKey === 'inviteCodeValidDays')
  inviteReward.inviteCodeValidDays = Number(validDaysItem?.configValue || 3)
  const monthlyEnabledItem = response.data.find((config) => config.configKey === 'monthlyQuotaRefreshEnabled')
  monthlyRefresh.monthlyQuotaRefreshEnabled = monthlyEnabledItem ? monthlyEnabledItem.configValue === '1' || monthlyEnabledItem.configValue === 'true' : false
  const monthlyAmountItem = response.data.find((config) => config.configKey === 'monthlyQuotaRefreshAmount')
  monthlyRefresh.monthlyQuotaRefreshAmount = Number(monthlyAmountItem?.configValue || 50000)
}

async function saveTrialQuota() {
  savingTrial.value = true
  try {
    await savePlatformConfigs('membership', [{ configKey: 'freeTrialQuota', configValue: String(trialQuota.value) }])
    ElMessage.success('免费试用 token 额度已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    savingTrial.value = false
  }
}

async function saveInviteReward() {
  savingInviteReward.value = true
  try {
    await savePlatformConfigs('membership', [
      { configKey: 'inviteRewardEnabled', configValue: inviteReward.inviteRewardEnabled ? '1' : '0' },
      { configKey: 'inviteRewardThreshold', configValue: String(inviteReward.inviteRewardThreshold) },
      { configKey: 'inviteRewardDays', configValue: String(inviteReward.inviteRewardDays) },
      { configKey: 'inviteBindHint', configValue: inviteReward.inviteBindHint || '' },
      { configKey: 'inviteCodeValidDays', configValue: String(inviteReward.inviteCodeValidDays) },
    ])
    ElMessage.success('邀请奖励会员配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    savingInviteReward.value = false
  }
}

async function saveMonthlyRefresh() {
  savingMonthlyRefresh.value = true
  try {
    await savePlatformConfigs('membership', [
      { configKey: 'monthlyQuotaRefreshEnabled', configValue: monthlyRefresh.monthlyQuotaRefreshEnabled ? '1' : '0' },
      { configKey: 'monthlyQuotaRefreshAmount', configValue: String(monthlyRefresh.monthlyQuotaRefreshAmount) },
    ])
    ElMessage.success('每月刷新配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    savingMonthlyRefresh.value = false
  }
}

async function loadPlans() {
  loading.value = true
  try {
    const response = await fetchAdminPlans({
      page: page.page,
      pageSize: page.pageSize,
      keyword: page.keyword,
      planType: activeType,
    })
    plans.value = response.data.items
    total.value = response.data.total
  } catch (error) {
    ElMessage.error(resolveApiError(error, '套餐列表加载失败'))
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.page = 1
  loadPlans()
}

function handlePageChange(nextPage) {
  page.page = nextPage
  loadPlans()
}

function openCreateDialog() {
  editingId.value = null
  fillForm({ planType: activeType, enabled: true, validityDays: 30, allowedFeatures: 'text,image,voice,video' })
  dialogVisible.value = true
}

function openEditDialog(row) {
  editingId.value = row.id
  fillForm(row)
  dialogVisible.value = true
}

async function submitPlan() {
  await formRef.value?.validate()
  try {
    const payload = { ...form }
    if (Array.isArray(payload.allowedFeatures)) {
      if (!payload.allowedFeatures.includes('text')) {
        payload.allowedFeatures.unshift('text')
      }
      payload.allowedFeatures = payload.allowedFeatures.join(',')
    }
    if (editingId.value) {
      await updateAdminPlan(editingId.value, payload)
      ElMessage.success('套餐已更新')
    } else {
      await createAdminPlan(payload)
      ElMessage.success('套餐已新增')
    }
    dialogVisible.value = false
    await loadPlans()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function togglePlan(row) {
  try {
    await updateAdminPlanStatus(row.id, !row.enabled)
    ElMessage.success(row.enabled ? '套餐已停用' : '套餐已启用')
    await loadPlans()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

async function removePlan(row) {
  try {
    await ElMessageBox.confirm(`确认删除套餐「${row.planName}」吗？`, '删除套餐', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteAdminPlan(row.id)
    ElMessage.success('套餐已删除')
    await loadPlans()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '删除失败'))
    }
  }
}

async function batchRemove() {
  if (!hasSelection.value) return
  try {
    await ElMessageBox.confirm(`确认删除选中的 ${selectedRows.value.length} 个套餐吗？`, '批量删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    for (const row of selectedRows.value) {
      await deleteAdminPlan(row.id)
    }
    ElMessage.success('已批量删除')
    await loadPlans()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '批量删除失败'))
    }
  }
}

function fillForm(plan = {}) {
  form.planType = 'MEMBER'
  form.planName = plan.planName || ''
  form.description = plan.description || ''
  form.price = Number(plan.price || 0)
  form.originalPrice = Number(plan.originalPrice || 0)
  form.validityDays = Number(plan.validityDays ?? 30)
  form.quotaTokens = Number(plan.quotaTokens || 0)
  form.leftLabel = plan.leftLabel || ''
  form.rightLabel = plan.rightLabel || ''
  form.sortOrder = Number(plan.sortOrder || 0)
  form.enabled = plan.enabled ?? true
  if (plan.allowedFeatures && typeof plan.allowedFeatures === 'string') {
    form.allowedFeatures = plan.allowedFeatures.split(',').map(f => f.trim()).filter(Boolean)
  } else {
    form.allowedFeatures = ['text']
  }
  form.contextTurns = plan.contextTurns ?? null
}

function formatValidity(days) {
  return Number(days) === 0 ? '永久有效' : `${days}天`
}

function formatAmount(amount) {
  return Number(amount || 0).toFixed(2)
}

function planTypeLabel(days) {
  const d = Number(days)
  if (d === 0) return '永久'
  if (d >= 300) return '年套餐'
  return '月套餐'
}

function planTypeTag(days) {
  const d = Number(days)
  if (d === 0) return 'danger'
  if (d >= 300) return 'warning'
  return 'success'
}

const sortedPlans = computed(() => {
  return [...plans.value].sort((a, b) => {
    const ta = a.validityDays === 0 ? 2 : (a.validityDays >= 300 ? 1 : 0)
    const tb = b.validityDays === 0 ? 2 : (b.validityDays >= 300 ? 1 : 0)
    if (ta !== tb) return ta - tb
    return Number(a.sortOrder || 0) - Number(b.sortOrder || 0)
  })
})

// 插入分组标题行，用于表格分组展示
const groupedPlans = computed(() => {
  const groups = [
    { label: '月套餐', key: 'month', icon: '🟢', validityFn: (d) => d > 0 && d < 300 },
    { label: '年套餐', key: 'year', icon: '🟡', validityFn: (d) => d >= 300 },
    { label: '永久套餐', key: 'perm', icon: '🔴', validityFn: (d) => d === 0 },
  ]
  const result = []
  for (const group of groups) {
    const items = sortedPlans.value.filter(p => group.validityFn(Number(p.validityDays)))
    if (items.length > 0) {
      result.push({ _isGroup: true, id: '_group_' + group.key, _groupLabel: group.label, _groupKey: group.key, _count: items.length })
      result.push(...items)
    }
  }
  return result
})

function tableRowClassName({ row }) {
  if (row._isGroup) return 'plan-group-row plan-group-' + row._groupKey
  return 'plan-type-' + (Number(row.validityDays) === 0 ? 'perm' : (Number(row.validityDays) >= 300 ? 'year' : 'month'))
}

function isSelectable(row) {
  return !row._isGroup
}

function onSelectionChange(rows) {
  selectedRows.value = rows.filter(r => !r._isGroup)
}

function planSpanMethod({ row, column, rowIndex, columnIndex }) {
  if (row._isGroup) {
    // 合并整行为一个单元格（共 11 列：selection + 10 个数据列）
    if (columnIndex === 0) {
      return [1, 11]
    }
    return [0, 0]
  }
}

onMounted(async () => {
  try {
    await loadTrialQuota()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '免费试用配置加载失败'))
  }
  await loadPlans()
})
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Plans</p>
        <h2>套餐管理</h2>
      </div>
    </div>

    <!-- 免费试用 -->
    <div class="payment-config-card">
      <div class="payment-config-header">
        <div>
          <h3>免费试用</h3>
          <p>新用户首次登录注册后的 token 总额度，用户端从 100% 开始，聊天消耗后按比例减少</p>
        </div>
      </div>
      <div class="payment-config-body">
        <el-form label-width="140px">
          <div class="payment-form-grid">
            <el-form-item label="试用 Token 额度">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="trialQuota" :min="0" :max="10000000" :step="1000" controls-position="right" />
                <el-button type="primary" :loading="savingTrial" @click="saveTrialQuota">保存</el-button>
              </div>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 每月刷新免费额度 -->
    <div class="payment-config-card" style="margin-top: 20px">
      <div class="payment-config-header">
        <div>
          <h3>每月刷新免费额度</h3>
          <p>每月1号凌晨自动为所有用户增加指定额度，可用于聊天消耗</p>
        </div>
        <el-switch v-model="monthlyRefresh.monthlyQuotaRefreshEnabled" active-text="已开启" inactive-text="已关闭" />
      </div>
      <div class="payment-config-body">
        <el-form label-width="140px">
          <div class="payment-form-grid">
            <el-form-item label="每月刷新额度">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="monthlyRefresh.monthlyQuotaRefreshAmount" :min="0" :max="10000000" :step="1000" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">token</span>
                <el-button type="primary" :loading="savingMonthlyRefresh" @click="saveMonthlyRefresh">保存</el-button>
              </div>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 邀请奖励会员 -->
    <div class="payment-config-card" style="margin-top: 20px">
      <div class="payment-config-header">
        <div>
          <h3>邀请奖励会员</h3>
          <p>用户每成功邀请指定人数新用户注册，自动赠送会员时长，时长顺延叠加</p>
        </div>
        <el-switch v-model="inviteReward.inviteRewardEnabled" active-text="已开启" inactive-text="已关闭" />
      </div>
      <div class="payment-config-body">
        <el-form label-width="140px">
          <div class="payment-form-grid">
            <el-form-item label="邀请人数门槛">
              <div style="display: flex; align-items: center; gap: 8px">
                <span style="color: #909399; font-size: 13px; white-space: nowrap">每邀请</span>
                <el-input-number v-model="inviteReward.inviteRewardThreshold" :min="1" :max="100" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">人</span>
              </div>
            </el-form-item>
            <el-form-item label="赠送会员天数">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="inviteReward.inviteRewardDays" :min="1" :max="3650" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">天</span>
              </div>
            </el-form-item>
            <el-form-item label="邀请码有效期">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="inviteReward.inviteCodeValidDays" :min="0" :max="365" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">天</span>
              </div>
            </el-form-item>
            <el-form-item label="填写提示文字">
              <el-input v-model="inviteReward.inviteBindHint" maxlength="100" placeholder="填写邀请码提示文字" />
            </el-form-item>
          </div>
          <div style="display: flex; justify-content: flex-end">
            <el-button type="primary" :loading="savingInviteReward" @click="saveInviteReward">保存邀请奖励配置</el-button>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 套餐列表 -->
    <div class="payment-config-card" style="margin-top: 20px">
      <div class="payment-config-header">
        <div>
          <h3>套餐列表</h3>
          <p>配置用户端可购买的会员套餐、价格、有效期和展示顺序</p>
        </div>
        <div class="plan-actions">
          <el-input
            v-model="page.keyword"
            class="plan-search"
            clearable
            placeholder="搜索套餐"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
          <el-button type="danger" plain :disabled="!hasSelection" @click="batchRemove">批量删除</el-button>
          <el-button type="primary" @click="openCreateDialog">新增套餐</el-button>
        </div>
      </div>
      <div class="payment-config-body">
        <el-table
          v-loading="loading"
          :data="groupedPlans"
          row-key="id"
          border
          empty-text="暂无套餐"
          :row-class-name="tableRowClassName"
          :selectable="isSelectable"
          :span-method="planSpanMethod"
          @selection-change="onSelectionChange"
        >
          <el-table-column type="selection" width="46" :selectable="isSelectable" />
          <el-table-column prop="planName" label="套餐名称" min-width="140">
            <template #default="{ row }">
              <div v-if="row._isGroup" class="plan-group-header">
                <span class="plan-group-dot" :class="'dot-' + row._groupKey"></span>
                <span class="plan-group-label">{{ row._groupLabel }}</span>
                <el-tag size="small" :type="row._groupKey === 'month' ? 'success' : (row._groupKey === 'year' ? 'warning' : 'danger')" effect="plain" round>{{ row._count }} 个套餐</el-tag>
              </div>
              <span v-else>{{ row.planName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag :type="planTypeTag(row.validityDays)" size="small">{{ planTypeLabel(row.validityDays) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="描述" min-width="190" show-overflow-tooltip />
          <el-table-column label="价格" width="96">
            <template #default="{ row }">{{ formatAmount(row.price) }}</template>
          </el-table-column>
          <el-table-column label="原价" width="96">
            <template #default="{ row }">{{ formatAmount(row.originalPrice) }}</template>
          </el-table-column>
          <el-table-column label="有效期" width="96">
            <template #default="{ row }">{{ formatValidity(row.validityDays) }}</template>
          </el-table-column>
          <el-table-column prop="sortOrder" label="排序" width="72" />
          <el-table-column label="功能权限" min-width="160">
            <template #default="{ row }">
              <div style="display: flex; flex-wrap: wrap; gap: 4px">
                <el-tag v-if="row.allowedFeatures && row.allowedFeatures.includes('text')" size="small">文本</el-tag>
                <el-tag v-if="row.allowedFeatures && row.allowedFeatures.includes('image')" size="small" type="primary">图片</el-tag>
                <el-tag v-if="row.allowedFeatures && row.allowedFeatures.includes('voice')" size="small" type="warning">语音</el-tag>
                <el-tag v-if="row.allowedFeatures && row.allowedFeatures.includes('video')" size="small" type="danger">视频</el-tag>
                <span v-if="!row.allowedFeatures" style="color: #909399; font-size: 12px">仅文本</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="88">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="190" fixed="right">
            <template #default="{ row }">
              <div class="plan-row-actions">
                <button type="button" class="plan-text-action" @click="openEditDialog(row)">编辑</button>
                <button type="button" class="plan-text-action warning" @click="togglePlan(row)">
                  {{ row.enabled ? '停用' : '启用' }}
                </button>
                <button type="button" class="plan-text-action danger" @click="removePlan(row)">删除</button>
              </div>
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
      </div>
    </div>
  </section>

  <!-- 新增/编辑弹窗 -->
  <el-dialog v-model="dialogVisible" width="680px" :title="editingId ? '编辑套餐' : '新增套餐'">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
      <div class="plan-form-grid">
        <el-form-item label="套餐名称" prop="planName">
          <el-input v-model="form.planName" maxlength="100" />
        </el-form-item>
        <el-form-item label="价格" prop="price">
          <el-input-number v-model="form.price" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="原价">
          <el-input-number v-model="form.originalPrice" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="有效期" prop="validityDays">
          <el-input-number v-model="form.validityDays" :min="0" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </div>
      <el-form-item label="功能权限">
        <el-checkbox-group v-model="form.allowedFeatures">
          <el-checkbox value="text" label="文本聊天" disabled />
          <el-checkbox value="image" label="图片理解" />
          <el-checkbox value="voice" label="语音识别" />
          <el-checkbox value="video" label="视频理解" />
        </el-checkbox-group>
        <div style="color: #909399; font-size: 12px; margin-top: 4px">
          勾选该套餐用户可用的多模态功能，文本聊天为基础功能不可关闭
        </div>
      </el-form-item>
      <el-form-item label="对话轮数">
        <div style="display: flex; align-items: center; gap: 8px">
          <el-input-number v-model="form.contextTurns" :min="0" :max="200" :step="5" controls-position="right" />
          <span style="color: #909399; font-size: 12px; white-space: nowrap">留空则使用全局配置（当前 40 轮）</span>
        </div>
      </el-form-item>
      <el-form-item label="Token 额度">
        <div style="display: flex; align-items: center; gap: 8px">
          <el-input-number v-model="form.quotaTokens" :min="0" :max="100000000" :step="10000" controls-position="right" />
          <span style="color: #909399; font-size: 12px; white-space: nowrap">购买后叠加到用户现有额度，会员到期后重置为免费额度</span>
        </div>
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitPlan">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.plan-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.plan-search {
  width: 230px;
}

.plan-row-actions {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.plan-text-action {
  min-width: 44px;
  height: 30px;
  border: 1px solid #d9e1ec;
  border-radius: 6px;
  background: #fff;
  color: #344054;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
  transition: border-color 0.18s, color 0.18s, background 0.18s;
}

.plan-text-action:hover,
.plan-text-action:focus {
  border-color: #5b9dff;
  color: #2f80ed;
  outline: none;
}

.plan-text-action.warning {
  border-color: rgba(229, 158, 54, 0.28);
  background: #fff8ec;
  color: #b66d0f;
}

.plan-text-action.warning:hover,
.plan-text-action.warning:focus {
  border-color: #e59e36;
  background: #fff2d9;
  color: #9f5d08;
}

.plan-text-action.danger {
  border-color: rgba(245, 108, 108, 0.28);
  background: #fff3f3;
  color: #d94a4a;
}

.plan-text-action.danger:hover,
.plan-text-action.danger:focus {
  border-color: #f56c6c;
  background: #ffe8e8;
  color: #c93636;
}

.plan-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

:deep(.plan-type-month td:first-child) {
  border-left: 3px solid #67c23a;
}

:deep(.plan-type-year td:first-child) {
  border-left: 3px solid #e6a23c;
}

:deep(.plan-type-perm td:first-child) {
  border-left: 3px solid #f56c6c;
}

/* 分组标题行 */
:deep(.plan-group-row) {
  background: #fafbfc !important;
}

:deep(.plan-group-row td) {
  padding: 10px 16px !important;
}

:deep(.plan-group-row:hover > td) {
  background: #f5f7fa !important;
}

.plan-group-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
  font-size: 14px;
  color: #303133;
}

.plan-group-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.dot-month { background: #67c23a; }
.dot-year { background: #e6a23c; }
.dot-perm { background: #f56c6c; }

.plan-group-label {
  letter-spacing: 0.5px;
}
</style>
