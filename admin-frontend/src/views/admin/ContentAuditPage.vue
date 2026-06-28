<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchAuditLogs, fetchSensitiveWords, addSensitiveWord, deleteSensitiveWord, toggleSensitiveWord, deleteAuditLog, batchDeleteAuditLogs } from '../../api/adminAudit'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const activeTab = ref('logs')

// Audit logs
const logs = ref([])
const logsLoading = ref(false)
const logsTotal = ref(0)
const logsPage = ref(1)
const logsPageSize = 20
const logFilters = reactive({
  userId: '',
  contentType: '',
  auditResult: '',
  keyword: '',
})
const selectedLogs = ref([])
const logTableRef = ref(null)

// Sensitive words
const words = ref([])
const wordsLoading = ref(false)
const wordCategory = ref('')
const newWord = reactive({ word: '', category: 'general' })
const batchDialogVisible = ref(false)
const batchWords = ref('')
const batchCategory = ref('general')

// Audit config
const configLoading = ref(false)
const auditConfig = reactive({
  enabled: true,
  textAuditEnabled: true,
  imageAuditEnabled: true,
  aiResponseAuditEnabled: true,
  autoBlockEnabled: false,
  autoBlockThreshold: 3,
})

const categoryOptions = [
  { label: '通用', value: 'general' },
  { label: '政治', value: 'political' },
  { label: '色情', value: 'porn' },
  { label: '暴力', value: 'violence' },
  { label: '垃圾广告', value: 'spam' },
  { label: '广告', value: 'ad' },
]

const contentTypeOptions = [
  { label: '文本', value: 'text' },
  { label: '图片', value: 'image' },
  { label: '视频', value: 'video' },
  { label: '语音', value: 'voice' },
  { label: 'AI回复', value: 'ai_response' },
]

const resultOptions = [
  { label: '通过', value: 'pass' },
  { label: '警告', value: 'warn' },
  { label: '拦截', value: 'block' },
]

// === Audit Logs ===
let logsLoadGeneration = 0

async function loadLogs() {
  const generation = ++logsLoadGeneration
  logsLoading.value = true
  try {
    const params = {
      offset: (logsPage.value - 1) * logsPageSize,
      limit: logsPageSize,
    }
    if (logFilters.userId) params.userId = logFilters.userId
    if (logFilters.contentType) params.contentType = logFilters.contentType
    if (logFilters.auditResult) params.auditResult = logFilters.auditResult
    if (logFilters.keyword) params.keyword = logFilters.keyword
    const response = await fetchAuditLogs(params)
    if (generation !== logsLoadGeneration) return
    logs.value = response.data.items
    logsTotal.value = response.data.total
  } catch (error) {
    if (generation !== logsLoadGeneration) return
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    if (generation === logsLoadGeneration) logsLoading.value = false
  }
}

function onLogSearch() {
  logsPage.value = 1
  loadLogs()
}

function onLogPageChange(page) {
  logsPage.value = page
  loadLogs()
}

async function handleDeleteLog(row) {
  try {
    await ElMessageBox.confirm(`确认删除该审核日志（ID: ${row.id}）吗？`, '删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteAuditLog(row.id)
    ElMessage.success('已删除')
    await loadLogs()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '删除失败'))
    }
  }
}

function handleSelectionChange(rows) {
  selectedLogs.value = rows
}

async function handleBatchDeleteLogs() {
  if (selectedLogs.value.length === 0) return
  try {
    await ElMessageBox.confirm(`确认删除选中的 ${selectedLogs.value.length} 条审核日志吗？`, '批量删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await batchDeleteAuditLogs(selectedLogs.value.map(r => r.id))
    ElMessage.success('已删除')
    selectedLogs.value = []
    await loadLogs()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '批量删除失败'))
    }
  }
}

// === Sensitive Words ===
let wordsLoadGeneration = 0

async function loadWords() {
  const generation = ++wordsLoadGeneration
  wordsLoading.value = true
  try {
    const params = {}
    if (wordCategory.value) params.category = wordCategory.value
    const response = await fetchSensitiveWords(params)
    if (generation !== wordsLoadGeneration) return
    words.value = response.data
  } catch (error) {
    if (generation !== wordsLoadGeneration) return
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    if (generation === wordsLoadGeneration) wordsLoading.value = false
  }
}

async function handleAddWord() {
  if (!newWord.word.trim()) {
    ElMessage.warning('请输入敏感词')
    return
  }
  try {
    await addSensitiveWord(newWord.word.trim(), newWord.category)
    ElMessage.success('添加成功')
    newWord.word = ''
    await loadWords()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '添加失败'))
  }
}

async function handleDeleteWord(row) {
  try {
    await ElMessageBox.confirm(`确认删除敏感词"${row.word}"吗？`, '删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteSensitiveWord(row.id)
    ElMessage.success('已删除')
    await loadWords()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(resolveApiError(error, '删除失败'))
    }
  }
}

async function handleToggleWord(row) {
  try {
    await toggleSensitiveWord(row.id, !row.enabled)
    ElMessage.success(row.enabled ? '已禁用' : '已启用')
    row.enabled = !row.enabled
  } catch (error) {
    ElMessage.error(resolveApiError(error, '操作失败'))
  }
}

async function handleBatchImport() {
  const lines = batchWords.value.split('\n').map(l => l.trim()).filter(Boolean)
  if (lines.length === 0) {
    ElMessage.warning('请输入至少一个敏感词')
    return
  }
  let success = 0
  let fail = 0
  for (const word of lines) {
    try {
      await addSensitiveWord(word, batchCategory.value)
      success++
    } catch {
      fail++
    }
  }
  if (success > 0) ElMessage.success(`成功导入 ${success} 个敏感词`)
  if (fail > 0) ElMessage.warning(`${fail} 个导入失败`)
  batchWords.value = ''
  batchDialogVisible.value = false
  await loadWords()
}

// === Audit Config ===
async function loadAuditConfig() {
  configLoading.value = true
  try {
    const response = await fetchPlatformConfigs('contentAudit')
    for (const item of response.data) {
      if (item.configKey === 'enabled') auditConfig.enabled = item.configValue === 'true' || item.configValue === '1'
      if (item.configKey === 'textAuditEnabled') auditConfig.textAuditEnabled = item.configValue === 'true' || item.configValue === '1'
      if (item.configKey === 'imageAuditEnabled') auditConfig.imageAuditEnabled = item.configValue === 'true' || item.configValue === '1'
      if (item.configKey === 'aiResponseAuditEnabled') auditConfig.aiResponseAuditEnabled = item.configValue === 'true' || item.configValue === '1'
      if (item.configKey === 'autoBlockEnabled') auditConfig.autoBlockEnabled = item.configValue === 'true' || item.configValue === '1'
      if (item.configKey === 'autoBlockThreshold') auditConfig.autoBlockThreshold = Number(item.configValue || 3)
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    configLoading.value = false
  }
}

async function saveAuditConfig() {
  configLoading.value = true
  try {
    await savePlatformConfigs('contentAudit', [
      { configKey: 'enabled', configValue: String(auditConfig.enabled) },
      { configKey: 'textAuditEnabled', configValue: String(auditConfig.textAuditEnabled) },
      { configKey: 'imageAuditEnabled', configValue: String(auditConfig.imageAuditEnabled) },
      { configKey: 'aiResponseAuditEnabled', configValue: String(auditConfig.aiResponseAuditEnabled) },
      { configKey: 'autoBlockEnabled', configValue: String(auditConfig.autoBlockEnabled) },
      { configKey: 'autoBlockThreshold', configValue: String(auditConfig.autoBlockThreshold) },
    ])
    ElMessage.success('审核配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    configLoading.value = false
  }
}

function formatTime(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function getContentTypeLabel(val) {
  const map = { text: '文本', image: '图片', video: '视频', voice: '语音', ai_response: 'AI回复' }
  return map[val] || val
}

function getResultType(val) {
  const map = { pass: 'success', warn: 'warning', block: 'danger' }
  return map[val] || 'info'
}

function getResultLabel(val) {
  const map = { pass: '通过', warn: '警告', block: '拦截' }
  return map[val] || val
}

function getCategoryLabel(val) {
  const map = { general: '通用', political: '政治', porn: '色情', violence: '暴力', spam: '垃圾广告', ad: '广告' }
  return map[val] || val
}

onMounted(() => {
  loadLogs()
  loadWords()
  loadAuditConfig()
})
</script>

<template>
  <section class="audit-page">
    <div class="table-header">
      <div>
        <p class="eyebrow">Content Audit</p>
        <h2>内容审核</h2>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="audit-tabs">
      <!-- Audit Logs Tab -->
      <el-tab-pane label="审核日志" name="logs">
        <div class="search-bar">
          <el-input v-model="logFilters.userId" placeholder="用户ID" clearable style="width: 120px" @keyup.enter="onLogSearch" @clear="onLogSearch" />
          <el-select v-model="logFilters.contentType" placeholder="内容类型" clearable style="width: 120px; margin-left: 8px" @change="onLogSearch">
            <el-option v-for="o in contentTypeOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-select v-model="logFilters.auditResult" placeholder="审核结果" clearable style="width: 120px; margin-left: 8px" @change="onLogSearch">
            <el-option v-for="o in resultOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-input v-model="logFilters.keyword" placeholder="搜索关键词..." clearable style="width: 200px; margin-left: 8px" @keyup.enter="onLogSearch" @clear="onLogSearch">
            <template #append>
              <el-button @click="onLogSearch">搜索</el-button>
            </template>
          </el-input>
          <el-button :loading="logsLoading" style="margin-left: 8px" @click="loadLogs">刷新</el-button>
          <el-button type="danger" plain :disabled="selectedLogs.length === 0" style="margin-left: 8px" @click="handleBatchDeleteLogs">批量删除（{{ selectedLogs.length }}）</el-button>
        </div>

        <el-table ref="logTableRef" v-loading="logsLoading" :data="logs" row-key="id" empty-text="暂无审核日志" style="margin-top: 12px" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="50" />
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="user_id" label="用户ID" width="90" />
          <el-table-column label="内容类型" width="100">
            <template #default="{ row }">
              <el-tag size="small">{{ getContentTypeLabel(row.content_type) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="original_content" label="内容摘要" min-width="200" show-overflow-tooltip />
          <el-table-column label="审核结果" width="90">
            <template #default="{ row }">
              <el-tag :type="getResultType(row.audit_result)" size="small">{{ getResultLabel(row.audit_result) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="violation_type" label="违规类型" width="120" show-overflow-tooltip />
          <el-table-column prop="violation_detail" label="违规详情" min-width="200" show-overflow-tooltip />
          <el-table-column label="时间" width="170">
            <template #default="{ row }">
              {{ formatTime(row.created_at) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="danger" plain @click="handleDeleteLog(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-pagination
          v-if="logsTotal > logsPageSize"
          style="margin-top: 16px; justify-content: flex-end"
          background
          layout="total, prev, pager, next"
          :total="logsTotal"
          :page-size="logsPageSize"
          :current-page="logsPage"
          @current-change="onLogPageChange"
        />
      </el-tab-pane>

      <!-- Sensitive Words Tab -->
      <el-tab-pane label="敏感词管理" name="words">
        <div style="display: flex; gap: 12px; margin-bottom: 16px; align-items: center">
          <el-input v-model="newWord.word" placeholder="输入敏感词" clearable style="width: 200px" @keyup.enter="handleAddWord" />
          <el-select v-model="newWord.category" style="width: 120px">
            <el-option v-for="o in categoryOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-button type="primary" @click="handleAddWord">添加</el-button>
          <el-button type="success" plain @click="batchDialogVisible = true">批量导入</el-button>
          <el-select v-model="wordCategory" placeholder="全部分类" clearable style="width: 120px; margin-left: auto" @change="loadWords">
            <el-option v-for="o in categoryOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-button :loading="wordsLoading" @click="loadWords">刷新</el-button>
        </div>

        <el-table v-loading="wordsLoading" :data="words" row-key="id" empty-text="暂无敏感词" style="margin-top: 12px">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="word" label="敏感词" min-width="200" />
          <el-table-column label="分类" width="120">
            <template #default="{ row }">
              <el-tag size="small" type="info">{{ getCategoryLabel(row.category) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? '启用' : '禁用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="添加时间" width="170">
            <template #default="{ row }">
              {{ formatTime(row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button size="small" :type="row.enabled ? 'warning' : 'success'" plain @click="handleToggleWord(row)">
                {{ row.enabled ? '禁用' : '启用' }}
              </el-button>
              <el-button size="small" type="danger" plain @click="handleDeleteWord(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- Audit Config Tab -->
      <el-tab-pane label="审核配置" name="config">
        <div class="config-card" v-loading="configLoading">
          <el-form label-position="top" class="config-form">
            <el-form-item label="内容审核总开关">
              <el-switch v-model="auditConfig.enabled" active-text="已开启" inactive-text="已关闭" />
              <span class="form-hint">关闭后所有内容审核功能暂停</span>
            </el-form-item>
            <el-form-item label="文本审核">
              <el-switch v-model="auditConfig.textAuditEnabled" active-text="已开启" inactive-text="已关闭" />
              <span class="form-hint">对用户发送的文本消息进行敏感词检测</span>
            </el-form-item>
            <el-form-item label="图片审核">
              <el-switch v-model="auditConfig.imageAuditEnabled" active-text="已开启" inactive-text="已关闭" />
              <span class="form-hint">对用户发送的图片进行NSFW检测（肤色比例分析）</span>
            </el-form-item>
            <el-form-item label="AI回复审核">
              <el-switch v-model="auditConfig.aiResponseAuditEnabled" active-text="已开启" inactive-text="已关闭" />
              <span class="form-hint">对AI生成的回复进行敏感词检测，违规内容将被替换为安全回复</span>
            </el-form-item>
            <el-form-item label="自动封禁">
              <el-switch v-model="auditConfig.autoBlockEnabled" active-text="已开启" inactive-text="已关闭" />
              <span class="form-hint">开启后，用户累计违规次数达到阈值将自动封禁账号</span>
            </el-form-item>
            <el-form-item label="自动封禁阈值">
              <el-input-number v-model="auditConfig.autoBlockThreshold" :min="1" :max="100" controls-position="right" />
              <span class="form-hint">用户累计违规次数达到此值后自动封禁账号</span>
            </el-form-item>
          </el-form>
          <div style="display: flex; justify-content: flex-end; margin-top: 24px">
            <el-button type="primary" :loading="configLoading" @click="saveAuditConfig">保存配置</el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="batchDialogVisible" title="批量导入敏感词" width="520px" @close="batchWords = ''">
      <el-input v-model="batchWords" type="textarea" :rows="10" placeholder="每行一个敏感词，例如：&#10;敏感词1&#10;敏感词2&#10;敏感词3" />
      <div style="margin-top: 12px">
        <span style="font-size: 14px; color: #606266; margin-right: 8px">分类</span>
        <el-select v-model="batchCategory" style="width: 160px">
          <el-option v-for="o in categoryOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
      </div>
      <template #footer>
        <el-button @click="batchDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleBatchImport">确认导入</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.audit-page {
  display: grid;
  gap: 16px;
}

.audit-tabs {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  border: 1px solid #e7edf3;
  box-shadow: 0 16px 42px rgba(15, 23, 42, 0.06);
}

.config-card {
  padding: 20px 0;
}

.config-form {
  max-width: 600px;
}

.config-form .el-form-item {
  margin-bottom: 20px;
}

.form-hint {
  display: block;
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}
</style>
