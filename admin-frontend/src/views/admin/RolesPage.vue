<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAdminRole,
  deleteAdminRole,
  fetchAdminRoles,
  fetchPendingRoleReviews,
  reviewAdminRole,
  updateAdminRole,
  updateAdminRoleStatus,
  uploadRoleAvatar,
} from '../../api/adminRoles'
import { fetchAdminModels } from '../../api/adminModels'
import { resolveApiError } from '../../api/http'
import { resolveAvatarUrl } from '../../utils/avatar'

const activeTab = ref('platform')
const roles = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const editingRoleId = ref(null)
const roleFormRef = ref(null)
const avatarUploading = ref(false)
const models = ref([])
const page = reactive({ page: 1, pageSize: 20 })
const roleForm = reactive({
  name: '',
  avatarUrl: '',
  description: '',
  tags: '',
  systemPrompt: '',
  personality: '',
  backstory: '',
  relationship: '',
  speakingStyle: '',
  hobbies: '',
  favoriteFoods: '',
  favoritePlaces: '',
  petPhrases: '',
  boundaries: '',
  modelName: '',
  temperature: 0.8,
  topP: 0.9,
  maxTokens: 1200,
  enabled: true,
  sortOrder: 0,
})
const rules = {
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  systemPrompt: [{ required: true, message: '请输入系统提示词', trigger: 'blur' }],
}

// Reviews (user roles) state
const reviewDialogVisible = ref(false)
const reviewingRole = ref(null)
const reviewForm = reactive({ reviewStatus: 'REJECTED', reviewRemark: '' })
const userKeyword = ref('')

watch(activeTab, () => {
  page.page = 1
  loadRoles()
})

let loadGeneration = 0

async function loadRoles() {
  const generation = ++loadGeneration
  loading.value = true
  try {
    if (activeTab.value === 'platform') {
      const response = await fetchAdminRoles(page)
      if (generation !== loadGeneration) return
      roles.value = response.data.items
      total.value = response.data.total
    } else {
      const params = { ...page }
      if (userKeyword.value.trim()) {
        params.keyword = userKeyword.value.trim()
      }
      const response = await fetchPendingRoleReviews(params)
      if (generation !== loadGeneration) return
      roles.value = response.data.items
      total.value = response.data.total
    }
  } catch (error) {
    if (generation !== loadGeneration) return
    ElMessage.error(resolveApiError(error, '角色列表加载失败'))
  } finally {
    if (generation === loadGeneration) loading.value = false
  }
}

async function loadModels() {
  try {
    const response = await fetchAdminModels({ enabledOnly: true })
    models.value = response.data
    if (!roleForm.modelName && models.value.length > 0) {
      const defaultModel = models.value.find(m => m.defaultModel) || models.value[0]
      roleForm.modelName = defaultModel.modelKey
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '模型列表加载失败'))
  }
}

function openCreateDialog() {
  editingRoleId.value = null
  fillForm()
  dialogVisible.value = true
}

function openEditDialog(role) {
  editingRoleId.value = role.id
  fillForm({ ...role, tags: role.tags.join(',') })
  dialogVisible.value = true
}

async function submitRole() {
  await roleFormRef.value?.validate()
  try {
    const payload = { ...roleForm }
    payload.characterConfig = buildCharacterConfig(payload)
    delete payload.personality
    delete payload.backstory
    delete payload.relationship
    delete payload.speakingStyle
    delete payload.hobbies
    delete payload.favoriteFoods
    delete payload.favoritePlaces
    delete payload.petPhrases
    delete payload.boundaries
    if (editingRoleId.value) {
      await updateAdminRole(editingRoleId.value, payload)
      ElMessage.success('角色已更新')
    } else {
      await createAdminRole(payload)
      ElMessage.success('角色已创建')
    }
    dialogVisible.value = false
    await loadRoles()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

function buildCharacterConfig(form) {
  const config = {}
  if (form.personality) config.personality = form.personality
  if (form.backstory) config.backstory = form.backstory
  if (form.relationship) config.relationship = form.relationship
  if (form.speakingStyle) config.speaking_style = form.speakingStyle
  if (form.hobbies) config.hobbies = form.hobbies.split(/[、,，]/).map(s => s.trim()).filter(Boolean)
  if (form.favoriteFoods) config.favorite_foods = form.favoriteFoods.split(/[、,，]/).map(s => s.trim()).filter(Boolean)
  if (form.favoritePlaces) config.favorite_places = form.favoritePlaces.split(/[、,，]/).map(s => s.trim()).filter(Boolean)
  if (form.petPhrases) config.pet_phrases = form.petPhrases.split('\n').map(s => s.trim()).filter(Boolean)
  if (form.boundaries) config.boundaries = form.boundaries
  return JSON.stringify(config)
}

async function toggleRole(row) {
  try {
    await updateAdminRoleStatus(row.id, !row.enabled)
    ElMessage.success(row.enabled ? '角色已禁用' : '角色已启用')
    await loadRoles()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '状态更新失败'))
  }
}

async function removeRole(row) {
  try {
    await ElMessageBox.confirm(`确认删除角色「${row.name}」吗？`, '删除角色', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteAdminRole(row.id)
    ElMessage.success('角色已删除')
    await loadRoles()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '删除失败'))
    }
  }
}

// User role operations
function openReviewDialog(row, status) {
  reviewingRole.value = row
  reviewForm.reviewStatus = status
  reviewForm.reviewRemark = ''
  reviewDialogVisible.value = true
}

async function banRole(row) {
  try {
    await ElMessageBox.confirm(`确认封禁「${row.name}」吗？封禁后该角色将被禁用。`, '封禁角色', {
      confirmButtonText: '确认封禁',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await reviewAdminRole(row.id, { reviewStatus: 'REJECTED', reviewRemark: '管理员封禁' })
    ElMessage.success('角色已封禁')
    await loadRoles()
  } catch (error) {
    if (error !== 'cancel' && error?.message !== 'cancel') {
      ElMessage.error(resolveApiError(error, '封禁失败'))
    }
  }
}

async function submitReview() {
  if (!reviewingRole.value) return
  try {
    await reviewAdminRole(reviewingRole.value.id, { ...reviewForm })
    ElMessage.success(reviewForm.reviewStatus === 'APPROVED' ? '角色已恢复' : '角色已封禁')
    reviewDialogVisible.value = false
    await loadRoles()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

function statusTag(row) {
  if (!row.enabled) return { text: '已封禁', type: 'danger' }
  if (row.reviewStatus === 'REJECTED') return { text: '已封禁', type: 'danger' }
  if (row.reviewStatus === 'APPROVED') return { text: '正常', type: 'success' }
  // 映射其他状态为中文
  const statusMap = {
    'NONE': '无需审核',
    'PENDING': '待审核',
    'APPROVED': '已通过',
    'REJECTED': '已拒绝'
  }
  return { text: statusMap[row.reviewStatus] || row.reviewStatus, type: 'info' }
}

function fillForm(role = {}) {
  roleForm.name = role.name || ''
  roleForm.avatarUrl = role.avatarUrl || ''
  roleForm.description = role.description || ''
  roleForm.tags = role.tags || ''
  roleForm.systemPrompt = role.systemPrompt || ''
  const cc = parseCharacterConfig(role.characterConfig)
  roleForm.personality = cc.personality || ''
  roleForm.backstory = cc.backstory || cc.background || ''
  roleForm.relationship = cc.relationship || ''
  roleForm.speakingStyle = cc.speakingStyle || cc.speaking_style || ''
  roleForm.hobbies = Array.isArray(cc.hobbies) ? cc.hobbies.join('、') : (cc.hobbies || '')
  roleForm.favoriteFoods = Array.isArray(cc.favorite_foods) ? cc.favorite_foods.join('、') : (cc.favorite_foods || '')
  roleForm.favoritePlaces = Array.isArray(cc.favorite_places) ? cc.favorite_places.join('、') : (cc.favorite_places || '')
  roleForm.petPhrases = Array.isArray(cc.pet_phrases) ? cc.pet_phrases.join('\n') : (cc.pet_phrases || '')
  roleForm.boundaries = cc.boundaries || ''
  roleForm.modelName = role.modelName || (models.value.length > 0 ? (models.value.find(m => m.defaultModel) || models.value[0]).modelKey : '')
  roleForm.temperature = Number(role.temperature ?? 0.8)
  roleForm.topP = Number(role.topP ?? 0.9)
  roleForm.maxTokens = Number(role.maxTokens ?? 1200)
  roleForm.enabled = role.enabled ?? true
  roleForm.sortOrder = Number(role.sortOrder ?? 0)
}

function parseCharacterConfig(characterConfig) {
  if (!characterConfig) return {}
  try {
    return JSON.parse(characterConfig)
  } catch {
    return {}
  }
}

function extractFromCharacterConfig(characterConfig, key) {
  if (!characterConfig) return ''
  try {
    const obj = JSON.parse(characterConfig)
    return obj[key] || ''
  } catch {
    return ''
  }
}

function mergeIntoCharacterConfig(characterConfig, key, value) {
  let obj = {}
  try {
    obj = characterConfig ? JSON.parse(characterConfig) : {}
  } catch {
    obj = {}
  }
  if (value) {
    obj[key] = value
  } else {
    delete obj[key]
  }
  return JSON.stringify(obj)
}

async function handleAvatarUpload(options) {
  avatarUploading.value = true
  try {
    const response = await uploadRoleAvatar(options.file)
    roleForm.avatarUrl = response.data.url
    ElMessage.success('头像上传成功')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '头像上传失败'))
  } finally {
    avatarUploading.value = false
  }
}

function handlePageChange(nextPage) {
  page.page = nextPage
  loadRoles()
}

onMounted(() => {
  loadRoles()
  loadModels()
})
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Role Management</p>
        <h2>角色管理</h2>
      </div>
      <div class="admin-actions">
        <el-button :loading="loading" @click="loadRoles">刷新</el-button>
        <el-button v-if="activeTab === 'platform'" type="primary" @click="openCreateDialog">新增角色</el-button>
      </div>
    </div>

    <!-- Search bar for user roles - below refresh button -->
    <div v-if="activeTab === 'user'" style="margin: 12px 0; display: flex; justify-content: flex-end; gap: 8px">
      <el-input v-model="userKeyword" placeholder="搜索角色名称、描述或手机号" clearable style="width: 300px" @clear="loadRoles" @keyup.enter="loadRoles" />
      <el-button @click="loadRoles">搜索</el-button>
    </div>

    <el-tabs v-model="activeTab" style="margin-bottom: 16px">
      <el-tab-pane label="平台角色" name="platform" />
      <el-tab-pane label="用户角色" name="user" />
    </el-tabs>

    <!-- Platform roles table -->
    <template v-if="activeTab === 'platform'">
      <el-table v-loading="loading" :data="roles" row-key="id" empty-text="暂无角色">
        <el-table-column label="角色" min-width="240">
          <template #default="{ row }">
            <div class="role-cell">
              <img :src="resolveAvatarUrl(row.avatarUrl)" :alt="row.name" />
              <div>
                <strong>{{ row.name }}</strong>
                <span>{{ row.description }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="标签" min-width="180">
          <template #default="{ row }">
            <div class="tag-row">
              <el-tag v-for="tag in row.tags" :key="tag" size="small">{{ tag }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="modelName" label="模型" width="150" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
            <el-button link :type="row.enabled ? 'warning' : 'success'" @click="toggleRole(row)">
              {{ row.enabled ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="danger" @click="removeRole(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>

    <!-- User roles table -->
    <template v-else>
      <el-table v-loading="loading" :data="roles" row-key="id" empty-text="暂无用户角色">
        <el-table-column label="角色" min-width="220">
          <template #default="{ row }">
            <div class="role-cell">
              <img :src="resolveAvatarUrl(row.avatarUrl)" :alt="row.name" />
              <div>
                <strong>{{ row.name }}</strong>
                <span>{{ row.description }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="标签" min-width="150">
          <template #default="{ row }">
            <div class="tag-row">
              <el-tag v-for="tag in row.tags" :key="tag" size="small">{{ tag }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="modelName" label="模型" width="130" />
        <el-table-column label="创建者" width="140">
          <template #default="{ row }">
            <span>{{ row.creatorPhone || '用户 #' + row.creatorUserId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row).type" size="small">{{ statusTag(row).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.enabled || row.reviewStatus === 'REJECTED'" link type="success" @click="openReviewDialog(row, 'APPROVED')">恢复</el-button>
            <el-button v-else link type="danger" @click="banRole(row)">封禁</el-button>
            <el-button link type="danger" @click="removeRole(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>

    <el-pagination
      class="admin-pagination"
      layout="prev, pager, next, total"
      :page-size="page.pageSize"
      :current-page="page.page"
      :total="total"
      @current-change="handlePageChange"
    />

    <!-- Platform role edit dialog -->
    <el-dialog v-model="dialogVisible" width="720px" :title="editingRoleId ? '编辑角色' : '新增角色'">
      <el-form ref="roleFormRef" :model="roleForm" :rules="rules" label-width="96px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="roleForm.name" maxlength="100" />
        </el-form-item>
        <el-form-item label="头像">
          <div class="avatar-upload-row">
            <div v-if="roleForm.avatarUrl" class="avatar-preview">
              <img :src="resolveAvatarUrl(roleForm.avatarUrl)" alt="头像" />
            </div>
            <el-upload
              :show-file-list="false"
              :http-request="handleAvatarUpload"
              accept="image/png,image/jpeg,image/webp,image/gif"
            >
              <el-button :loading="avatarUploading" type="primary" plain size="small">
                {{ roleForm.avatarUrl ? '更换头像' : '上传头像' }}
              </el-button>
            </el-upload>
            <el-input
              v-model="roleForm.avatarUrl"
              placeholder="或手动输入头像 URL"
              maxlength="500"
              style="flex: 1; margin-left: 8px"
            />
          </div>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="roleForm.description" type="textarea" maxlength="1000" :rows="3" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="roleForm.tags" placeholder="情绪陪伴,温柔,日常" maxlength="500" />
        </el-form-item>
        <el-form-item label="系统提示词" prop="systemPrompt">
          <el-input v-model="roleForm.systemPrompt" type="textarea" maxlength="8000" :rows="5" />
        </el-form-item>
        <el-divider content-position="left">角色配置</el-divider>
        <el-form-item label="人设">
          <el-input v-model="roleForm.personality" type="textarea" maxlength="800" :rows="3" placeholder="性格、说话方式、和用户之间的关系" />
        </el-form-item>
        <el-form-item label="背景">
          <el-input v-model="roleForm.backstory" type="textarea" maxlength="1200" :rows="3" placeholder="过往、所处的世界、和用户相遇的设定" />
        </el-form-item>
        <el-form-item label="说话风格">
          <el-input v-model="roleForm.speakingStyle" type="textarea" maxlength="800" :rows="2" placeholder="口头禅、语气、用词偏好" />
        </el-form-item>
        <el-form-item label="记忆">
          <el-input v-model="roleForm.relationship" type="textarea" maxlength="1000" :rows="2" placeholder="希望 TA 记住的称呼、口味、习惯、重要事件" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="爱好">
            <el-input v-model="roleForm.hobbies" type="textarea" :rows="2" placeholder="用顿号分隔，如：喝咖啡、看书" />
          </el-form-item>
          <el-form-item label="喜欢的食物">
            <el-input v-model="roleForm.favoriteFoods" type="textarea" :rows="2" placeholder="用顿号分隔，如：拿铁、草莓蛋糕" />
          </el-form-item>
          <el-form-item label="喜欢的地方">
            <el-input v-model="roleForm.favoritePlaces" type="textarea" :rows="2" placeholder="用顿号分隔，如：咖啡店、书店" />
          </el-form-item>
          <el-form-item label="口头禅">
            <el-input v-model="roleForm.petPhrases" type="textarea" :rows="2" placeholder="每行一句，如：诶你今天在干嘛" />
          </el-form-item>
        </div>
        <el-form-item label="边界">
          <el-input v-model="roleForm.boundaries" type="textarea" maxlength="800" :rows="2" placeholder="不可逾越的底线" />
        </el-form-item>
        <el-divider content-position="left">模型与参数</el-divider>
        <el-form-item label="模型">
          <el-select v-model="roleForm.modelName" filterable placeholder="请选择角色使用模型">
            <el-option
              v-for="model in models"
              :key="model.modelKey"
              :label="`${model.displayName}（${model.modelKey}）`"
              :value="model.modelKey"
            />
          </el-select>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="温度">
            <el-input-number v-model="roleForm.temperature" :min="0" :max="2" :step="0.05" />
          </el-form-item>
          <el-form-item label="Top P">
            <el-input-number v-model="roleForm.topP" :min="0" :max="1" :step="0.05" />
          </el-form-item>
          <el-form-item label="Token">
            <el-input-number v-model="roleForm.maxTokens" :min="100" :max="8000" :step="100" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="roleForm.sortOrder" :min="0" :max="9999" />
          </el-form-item>
        </div>
        <el-form-item label="启用">
          <el-switch v-model="roleForm.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRole">保存</el-button>
      </template>
    </el-dialog>

    <!-- User role ban/restore dialog -->
    <el-dialog
      v-model="reviewDialogVisible"
      width="420px"
      :title="reviewForm.reviewStatus === 'APPROVED' ? '恢复角色' : '封禁角色'"
    >
      <div v-if="reviewingRole" class="review-summary">
        <strong>{{ reviewingRole.name }}</strong>
        <p>{{ reviewingRole.description }}</p>
      </div>
      <el-form label-width="60px">
        <el-form-item label="备注">
          <el-input v-model="reviewForm.reviewRemark" type="textarea" maxlength="500" :rows="3" placeholder="可选，填写封禁/恢复原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button :type="reviewForm.reviewStatus === 'APPROVED' ? 'success' : 'danger'" @click="submitReview">
          {{ reviewForm.reviewStatus === 'APPROVED' ? '确认恢复' : '确认封禁' }}
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>
