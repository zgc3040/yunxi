<script setup>
import { onMounted, reactive, ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createAdminModel, deleteAdminModel, fetchAdminModels, updateAdminModel, testAdminModel } from '../../api/adminModels'
import { fetchActiveModel, refreshModelPool, switchActiveModel } from '../../api/adminErrorLogs'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const models = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const activeModelKey = ref('')
const poolRefreshing = ref(false)
const testingModelId = ref(null)
const promptDialogVisible = ref(false)
const promptTemplate = ref('')
const promptSaving = ref(false)
const voiceModelKey = ref('')
const videoModelKey = ref('')
const guestAllowedFeatures = ref(['text'])

const form = reactive({
  modelKey: '',
  displayName: '',
  provider: '',
  baseUrl: '',
  apiKey: '',
  enabled: true,
  defaultModel: false,
})
const rules = {
  modelKey: [{ required: true, message: '请输入模型标识', trigger: 'blur' }],
  displayName: [{ required: true, message: '请输入模型名称', trigger: 'blur' }],
}

const enabledModels = computed(() => models.value.filter(m => m.enabled))

async function loadModels() {
  loading.value = true
  try {
    const response = await fetchAdminModels()
    models.value = response.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '模型列表加载失败'))
  } finally {
    loading.value = false
  }
}

async function loadActiveModel() {
  try {
    const response = await fetchActiveModel()
    activeModelKey.value = response.data.activeModelKey || ''
  } catch (_) {}
}

async function loadMultimodalConfig() {
  try {
    const response = await fetchPlatformConfigs('chat')
    for (const item of response.data) {
      if (item.configKey === 'voiceModelKey') voiceModelKey.value = item.configValue || ''
      if (item.configKey === 'videoModelKey') videoModelKey.value = item.configValue || ''
      if (item.configKey === 'guestAllowedFeatures') guestAllowedFeatures.value = (item.configValue || 'text').split(',')
    }
  } catch (_) {}
}

async function handleSwitchModel(modelKey) {
  try {
    await switchActiveModel(modelKey)
    activeModelKey.value = modelKey
    ElMessage.success('已切换活跃模型')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '切换失败'))
  }
}

async function handleRefreshPool() {
  poolRefreshing.value = true
  try {
    await refreshModelPool()
    await loadActiveModel()
    ElMessage.success('模型池已刷新')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '刷新失败'))
  } finally {
    poolRefreshing.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  fillForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  editingId.value = row.id
  fillForm(row)
  dialogVisible.value = true
}

async function submitModel() {
  await formRef.value?.validate()
  try {
    if (editingId.value) {
      await updateAdminModel(editingId.value, { ...form })
      ElMessage.success('模型已更新')
    } else {
      await createAdminModel({ ...form })
      ElMessage.success('模型已新增')
    }
    dialogVisible.value = false
    await loadModels()
    await loadActiveModel()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function removeModel(row) {
  try {
    await ElMessageBox.confirm(`确认删除模型「${row.displayName}」吗？`, '删除模型', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteAdminModel(row.id)
    ElMessage.success('模型已删除')
    await loadModels()
    await loadActiveModel()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '删除失败'))
    }
  }
}

function fillForm(model = {}) {
  form.modelKey = model.modelKey || ''
  form.displayName = model.displayName || ''
  form.provider = model.provider || ''
  form.baseUrl = model.baseUrl || ''
  form.apiKey = ''
  form.enabled = model.enabled ?? true
  form.defaultModel = model.defaultModel ?? false
}

async function handleTestModel() {
  if (!editingId.value) return
  testingModelId.value = editingId.value
  try {
    await testAdminModel(editingId.value)
    ElMessage.success('测试成功')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '模型测试失败'))
  } finally {
    testingModelId.value = null
  }
}

onMounted(() => {
  loadModels()
  loadActiveModel()
  loadMultimodalConfig()
})

async function openPromptDialog() {
  promptDialogVisible.value = true
  try {
    const response = await fetchPlatformConfigs('chat')
    for (const item of response.data) {
      if (item.configKey === 'globalPromptTemplate') {
        promptTemplate.value = item.configValue || ''
      }
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载全局模板失败'))
  }
}

async function savePromptTemplate() {
  promptSaving.value = true
  try {
    await savePlatformConfigs('chat', [{ configKey: 'globalPromptTemplate', configValue: promptTemplate.value }])
    ElMessage.success('全局模板已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存全局模板失败'))
  } finally {
    promptSaving.value = false
  }
}

async function handleVoiceModelChange(val) {
  voiceModelKey.value = val
  try {
    await savePlatformConfigs('chat', [{ configKey: 'voiceModelKey', configValue: val }])
    ElMessage.success('语音识别模型已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function handleVideoModelChange(val) {
  videoModelKey.value = val
  try {
    await savePlatformConfigs('chat', [{ configKey: 'videoModelKey', configValue: val }])
    ElMessage.success('视频理解模型已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

function handleGuestFeaturesChange(val) {
  if (!val.includes('text')) {
    guestAllowedFeatures.value = ['text', ...val.filter(v => v !== 'text')]
  }
  const features = [...new Set(['text', ...guestAllowedFeatures.value])].join(',')
  savePlatformConfigs('chat', [{ configKey: 'guestAllowedFeatures', configValue: features }])
    .then(() => ElMessage.success('非会员权限已保存'))
    .catch(error => ElMessage.error(resolveApiError(error, '保存失败')))
}
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Model Management</p>
        <h2>聊天模型</h2>
      </div>
      <div class="admin-actions">
        <el-button :loading="poolRefreshing" @click="handleRefreshPool">刷新模型池</el-button>
        <el-button :loading="loading" @click="loadModels">刷新</el-button>
        <el-button @click="openPromptDialog">全局模板</el-button>
        <el-button type="primary" @click="openCreateDialog">新增模型</el-button>
      </div>
    </div>

    <div class="model-status-bar" style="margin-bottom: 12px; padding: 12px 16px; background: #f5f7fa; border-radius: 8px; display: flex; flex-wrap: wrap; align-items: center; gap: 20px">
      <div style="display: flex; align-items: center; gap: 8px">
        <span style="color: #606266; font-weight: 500; white-space: nowrap">聊天模型：</span>
        <el-tag type="success" size="large">{{ activeModelKey || '无' }}</el-tag>
      </div>
      <div style="display: flex; align-items: center; gap: 8px">
        <span style="color: #606266; font-weight: 500; white-space: nowrap">语音识别：</span>
        <el-select v-model="voiceModelKey" placeholder="选择语音模型" clearable style="width: 180px" @change="handleVoiceModelChange">
          <el-option v-for="m in enabledModels" :key="m.modelKey" :label="m.displayName" :value="m.modelKey" />
        </el-select>
      </div>
      <div style="display: flex; align-items: center; gap: 8px">
        <span style="color: #606266; font-weight: 500; white-space: nowrap">视频理解：</span>
        <el-select v-model="videoModelKey" placeholder="选择视频模型" clearable style="width: 180px" @change="handleVideoModelChange">
          <el-option v-for="m in enabledModels" :key="m.modelKey" :label="m.displayName" :value="m.modelKey" />
        </el-select>
      </div>
      <span style="color: #909399; font-size: 12px">聊天模型自动容灾切换，语音/视频模型选择后立即生效</span>
    </div>

    <div style="margin-bottom: 12px; padding: 12px 16px; background: #fdf6ec; border-radius: 8px; display: flex; flex-wrap: wrap; align-items: center; gap: 12px">
      <span style="color: #606266; font-weight: 500; white-space: nowrap">非会员功能权限：</span>
      <el-checkbox-group v-model="guestAllowedFeatures" @change="handleGuestFeaturesChange">
        <el-checkbox label="text" disabled>文本</el-checkbox>
        <el-checkbox label="image">图片理解</el-checkbox>
        <el-checkbox label="voice">语音识别</el-checkbox>
        <el-checkbox label="video">视频理解</el-checkbox>
      </el-checkbox-group>
      <span style="color: #909399; font-size: 12px">未开通会员的用户可用的功能，文本始终可用</span>
    </div>

    <div v-loading="loading" class="model-card-grid">
      <div v-if="!models.length && !loading" class="model-empty">暂无模型</div>
      <div v-for="row in models" :key="row.id" class="model-card" :class="{ active: row.modelKey === activeModelKey }">
        <div class="model-card-header">
          <div class="model-card-title">
            <strong>{{ row.displayName }}</strong>
            <div class="model-card-tags">
              <el-tag v-if="row.modelKey === activeModelKey" type="success" size="small">活跃中</el-tag>
              <el-tag v-else-if="row.enabled" type="success" size="small">启用</el-tag>
              <el-tag v-else type="info" size="small">禁用</el-tag>
              <el-tag v-if="row.defaultModel" type="warning" size="small">默认</el-tag>
              <el-tag v-if="row.modelKey === voiceModelKey" type="primary" size="small">语音识别</el-tag>
              <el-tag v-if="row.modelKey === videoModelKey" type="danger" size="small">视频理解</el-tag>
            </div>
          </div>
        </div>
        <table class="model-card-table">
          <tr>
            <td class="model-field-label">模型标识</td>
            <td class="model-field-value">{{ row.modelKey }}</td>
          </tr>
          <tr>
            <td class="model-field-label">厂商</td>
            <td class="model-field-value">{{ row.provider || '-' }}</td>
          </tr>
          <tr>
            <td class="model-field-label">接口地址</td>
            <td class="model-field-value model-url" :title="row.baseUrl">{{ row.baseUrl || '-' }}</td>
          </tr>
          <tr>
            <td class="model-field-label">API Key</td>
            <td class="model-field-value">
              <el-tag :type="row.apiKeyConfigured ? 'success' : 'info'" size="small">
                {{ row.apiKeyConfigured ? '已配置' : '未配置' }}
              </el-tag>
            </td>
          </tr>
        </table>
        <div class="model-card-actions">
          <el-button
            v-if="row.enabled && row.modelKey !== activeModelKey"
            size="small"
            type="success"
            plain
            @click="handleSwitchModel(row.modelKey)"
          >
            切换
          </el-button>
          <el-button size="small" type="primary" plain @click="openEditDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="removeModel(row)">删除</el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" width="620px" :title="editingId ? '编辑模型' : '新增模型'">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="模型标识" prop="modelKey">
          <el-input v-model="form.modelKey" placeholder="mimo-v2.5-pro" maxlength="100" />
        </el-form-item>
        <el-form-item label="模型名称" prop="displayName">
          <el-input v-model="form.displayName" placeholder="MiMo v2.5 Pro" maxlength="100" />
        </el-form-item>
        <el-form-item label="厂商">
          <el-input v-model="form.provider" placeholder="xiaomi / deepseek / openai" maxlength="60" />
        </el-form-item>
        <el-form-item label="接口地址">
          <el-input v-model="form.baseUrl" placeholder="https://api.example.com" maxlength="500" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input
            v-model="form.apiKey"
            type="password"
            show-password
            maxlength="500"
            :placeholder="editingId ? '留空则不修改原密钥' : '请输入模型 API Key'"
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <el-form-item label="默认模型">
          <el-switch v-model="form.defaultModel" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <el-button
            v-if="editingId"
            type="warning"
            plain
            :loading="testingModelId === editingId"
            @click="handleTestModel"
          >
            测试模型
          </el-button>
          <span v-else></span>
          <div>
            <el-button @click="dialogVisible = false">取消</el-button>
            <el-button type="primary" @click="submitModel">保存</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <el-dialog
      v-model="promptDialogVisible"
      title="全局 Prompt 模板"
      width="700px"
      destroy-on-close
    >
      <el-form label-width="0">
        <el-form-item>
          <el-input
            v-model="promptTemplate"
            type="textarea"
            :autosize="{ minRows: 12, maxRows: 24 }"
            placeholder="全局 Prompt 模板，所有大模型统一使用。支持 {tone} 占位符，会被替换为角色的说话风格。"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="promptDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="promptSaving" @click="savePromptTemplate">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>
