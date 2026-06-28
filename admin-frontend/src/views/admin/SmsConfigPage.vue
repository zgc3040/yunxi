<script setup>
import { onMounted, reactive, ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchSmsProviders, fetchSmsTemplates, addSmsProvider, removeSmsProvider, fetchSmsProviderConfig, saveSmsProviderConfig, switchSmsProvider, testSmsSend, fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminSms'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const providers = ref([])
const templates = ref([])
const globalForm = reactive({ enabled: 'true', codeExpireMinutes: 5, codeLength: '6', intervalSeconds: '60' })

// Config dialog
const dialogVisible = ref(false)
const dialogProvider = ref(null)
const dialogFields = ref([])
const dialogForm = reactive({})
const dialogSaving = ref(false)
const dialogTesting = ref(false)
const testPhone = ref('')

// Add provider dialog
const addDialogVisible = ref(false)

const basicFields = computed(() => dialogFields.value.filter(f => f.group === 'basic'))
const templateFields = computed(() => dialogFields.value.filter(f => f.group === 'template'))

async function loadProviders() {
  loading.value = true
  try {
    const [provRes, cfgRes, tplRes] = await Promise.all([
      fetchSmsProviders(),
      fetchPlatformConfigs('sms'),
      fetchSmsTemplates(),
    ])
    providers.value = provRes.data
    templates.value = tplRes.data
    for (const item of cfgRes.data) {
      if (item.configKey === 'enabled') globalForm.enabled = item.configValue || 'true'
      if (item.configKey === 'expireSeconds') globalForm.codeExpireMinutes = Math.round(parseInt(item.configValue || '300', 10) / 60) || 5
      if (item.configKey === 'codeLength') globalForm.codeLength = item.configValue || '6'
      if (item.configKey === 'intervalSeconds') globalForm.intervalSeconds = item.configValue || '60'
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载失败'))
  } finally {
    loading.value = false
  }
}

async function saveGlobalConfig() {
  try {
    await savePlatformConfigs('sms', [
      { configKey: 'enabled', configValue: globalForm.enabled },
      { configKey: 'expireSeconds', configValue: String(globalForm.codeExpireMinutes * 60) },
      { configKey: 'codeLength', configValue: globalForm.codeLength },
      { configKey: 'intervalSeconds', configValue: globalForm.intervalSeconds },
    ])
    ElMessage.success('全局参数已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  }
}

async function handleSwitchProvider(provider) {
  try {
    await ElMessageBox.confirm(
      `确认切换到「${provider.name}」吗？切换后立即生效。`,
      '切换短信供应商',
      { confirmButtonText: '确认切换', cancelButtonText: '取消', type: 'warning' }
    )
    await switchSmsProvider(provider.provider)
    ElMessage.success('已切换到 ' + provider.name)
    await loadProviders()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '切换失败'))
  }
}

async function handleAddProvider(template) {
  try {
    await addSmsProvider(template.id)
    ElMessage.success('已添加「' + template.name + '」')
    addDialogVisible.value = false
    await loadProviders()
    // 自动打开配置弹窗
    const newProvider = providers.value.find(p => p.provider === template.id)
    if (newProvider) openConfigDialog(newProvider)
  } catch (error) {
    ElMessage.error(resolveApiError(error, '添加失败'))
  }
}

async function handleRemoveProvider(p) {
  try {
    await ElMessageBox.confirm(
      `确认删除「${p.name}」吗？配置将被清除，无法恢复。`,
      '删除供应商',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    await removeSmsProvider(p.provider)
    ElMessage.success('已删除')
    await loadProviders()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(resolveApiError(error, '删除失败'))
  }
}

async function openConfigDialog(provider) {
  dialogProvider.value = provider
  testPhone.value = ''
  try {
    const response = await fetchSmsProviderConfig(provider.provider)
    dialogFields.value = (provider.fields || []).map(f => ({ ...f }))
    for (const f of dialogFields.value) {
      const val = response.data[f.key] || ''
      if (val === '__CONFIGURED__') {
        dialogForm[f.key] = ''
        f._configured = true
      } else {
        dialogForm[f.key] = val
        f._configured = false
      }
    }
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error(resolveApiError(error, '加载配置失败'))
  }
}

async function handleSaveProviderConfig() {
  // 校验必填
  for (const f of dialogFields.value) {
    if (f.required && !dialogForm[f.key]?.trim() && !f._configured) {
      ElMessage.warning('请填写必填项：' + f.label)
      return
    }
  }
  dialogSaving.value = true
  try {
    const config = {}
    for (const f of dialogFields.value) {
      config[f.key] = dialogForm[f.key] || ''
    }
    await saveSmsProviderConfig(dialogProvider.value.provider, config)
    ElMessage.success('供应商配置已保存')
    dialogVisible.value = false
    await loadProviders()
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    dialogSaving.value = false
  }
}

async function handleTestSend() {
  if (!testPhone.value) {
    ElMessage.warning('请输入测试手机号')
    return
  }
  dialogTesting.value = true
  try {
    await testSmsSend(testPhone.value, dialogProvider.value?.provider)
    ElMessage.success('测试验证码已发送，请检查手机')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '发送失败'))
  } finally {
    dialogTesting.value = false
  }
}

onMounted(loadProviders)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">SMS Config</p>
        <h2>短信验证码配置</h2>
      </div>
      <div style="display: flex; gap: 8px;">
        <el-button :loading="loading" @click="loadProviders">刷新</el-button>
        <el-button type="primary" @click="addDialogVisible = true">添加供应商</el-button>
      </div>
    </div>

    <!-- 全局参数 -->
    <div class="payment-config-card" style="margin-bottom: 20px;">
      <div class="payment-config-header">
        <div>
          <h3>全局参数</h3>
          <p>所有供应商通用的验证码参数</p>
        </div>
        <el-switch v-model="globalForm.enabled" active-value="true" inactive-value="false" active-text="已启用" inactive-text="已禁用" />
      </div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="验证码有效期">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="globalForm.codeExpireMinutes" :min="1" :max="30" :step="1" controls-position="right" />
                <span style="color: #909399; font-size: 13px">分钟</span>
              </div>
            </el-form-item>
            <el-form-item label="验证码长度">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="globalForm.codeLength" :min="4" :max="8" :step="1" controls-position="right" />
                <span style="color: #909399; font-size: 13px">位</span>
              </div>
            </el-form-item>
            <el-form-item label="发送间隔">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="globalForm.intervalSeconds" :min="1" :max="600" :step="10" controls-position="right" />
                <span style="color: #909399; font-size: 13px">秒</span>
              </div>
            </el-form-item>
          </div>
          <div style="text-align: right; margin-top: 8px;">
            <el-button type="primary" size="small" @click="saveGlobalConfig">保存全局参数</el-button>
          </div>
        </el-form>
      </div>
    </div>

    <!-- 供应商卡片 -->
    <div v-loading="loading" style="display: grid; grid-template-columns: repeat(auto-fill, minmax(360px, 1fr)); gap: 16px;">
      <div v-for="p in providers" :key="p.provider" class="sms-provider-card" :class="{ active: p.active }">
        <div class="sms-card-header">
          <div>
            <strong style="font-size: 16px;">{{ p.name }}</strong>
            <p style="margin: 4px 0 0; font-size: 12px; color: #909399;">{{ p.description }}</p>
          </div>
          <div style="display: flex; gap: 6px; align-items: center;">
            <el-tag v-if="p.active" type="success" size="small">当前使用中</el-tag>
            <el-tag v-if="p.configured" type="success" size="small" effect="plain">已配置</el-tag>
            <el-tag v-else type="warning" size="small" effect="plain">未配置</el-tag>
          </div>
        </div>

        <div v-if="p.provider === 'mock'" style="margin: 12px 0 0; padding: 10px 12px; background: #fdf6ec; border-radius: 6px; border: 1px solid #faecd8; font-size: 12px; color: #e6a23c;">
          验证码固定为 <strong>123456</strong>，不发送真实短信，仅用于开发测试。
        </div>

        <div v-if="p.provider !== 'mock' && p.fields && p.fields.length" style="margin: 12px 0 0;">
          <table style="width: 100%; font-size: 12px; color: #606266;">
            <tr v-for="f in p.fields.filter(x => x.required).slice(0, 5)" :key="f.key">
              <td style="padding: 2px 8px 2px 0; color: #909399; white-space: nowrap;">{{ f.label }}</td>
              <td style="padding: 2px 0;">
                <span v-if="f.configured" style="color: #67c23a;">已填</span>
                <span v-else style="color: #f56c6c;">必填</span>
              </td>
            </tr>
          </table>
        </div>

        <div style="margin-top: 16px; display: flex; gap: 8px; justify-content: space-between;">
          <div style="display: flex; gap: 8px;">
            <el-button type="primary" plain size="small" @click="openConfigDialog(p)">配置</el-button>
            <el-button v-if="!p.active" type="success" plain size="small" @click="handleSwitchProvider(p)">切换为当前</el-button>
            <el-button v-else type="success" size="small" disabled>当前使用中</el-button>
          </div>
          <el-button v-if="!p.builtin" type="danger" plain size="small" @click="handleRemoveProvider(p)">删除</el-button>
        </div>
      </div>
    </div>

    <!-- 配置弹窗 -->
    <el-dialog v-model="dialogVisible" :title="(dialogProvider?.name || '') + ' - 配置'" width="680px" destroy-on-close>
      <div style="max-height: 60vh; overflow-y: auto; padding-right: 8px;">
        <!-- 基础配置 -->
        <template v-if="basicFields.length">
          <h4 style="margin: 0 0 12px; font-size: 14px; color: #303133; display: flex; align-items: center; gap: 8px;">
            <span style="display: inline-block; width: 3px; height: 14px; background: #409eff; border-radius: 2px;"></span>
            基础配置
          </h4>
          <el-form label-width="120px">
            <el-form-item v-for="f in basicFields" :key="f.key" :label="f.label">
              <template #label>
                <span>{{ f.label }}</span>
                <span v-if="f.required" style="color: #f56c6c; margin-left: 2px;">*</span>
              </template>
              <el-input
                v-model="dialogForm[f.key]"
                :type="f.secret ? 'password' : 'text'"
                :show-password="f.secret"
                :placeholder="f._configured ? '已配置，留空不修改' : f.placeholder"
                maxlength="500"
              />
            </el-form-item>
          </el-form>
        </template>

        <!-- 场景模板 -->
        <template v-if="templateFields.length">
          <h4 style="margin: 20px 0 12px; font-size: 14px; color: #303133; display: flex; align-items: center; gap: 8px;">
            <span style="display: inline-block; width: 3px; height: 14px; background: #e6a23c; border-radius: 2px;"></span>
            场景模板
            <span style="font-size: 12px; color: #909399; font-weight: normal;">（留空则使用默认模板）</span>
          </h4>
          <el-form label-width="120px">
            <el-form-item v-for="f in templateFields" :key="f.key" :label="f.label">
              <el-input
                v-model="dialogForm[f.key]"
                :placeholder="f.placeholder"
                maxlength="500"
              />
            </el-form-item>
          </el-form>
        </template>

        <!-- 无字段提示 -->
        <p v-if="!dialogFields.length" style="color: #909399; font-size: 13px; text-align: center; padding: 20px 0;">
          此供应商无需额外配置。
        </p>
      </div>

      <!-- 测试发送 -->
      <div style="margin-top: 20px; padding: 16px; background: #f5f7fa; border-radius: 8px;">
        <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 8px;">
          <span style="font-size: 14px; font-weight: 500; color: #303133;">测试发送</span>
          <span v-if="dialogProvider?.provider === 'mock'" style="font-size: 12px; color: #e6a23c;">Mock 模式验证码: 123456</span>
        </div>
        <div style="display: flex; gap: 8px; align-items: center;">
          <el-input v-model="testPhone" placeholder="输入手机号" style="width: 200px;" />
          <el-button :loading="dialogTesting" @click="handleTestSend">发送测试验证码</el-button>
        </div>
      </div>

      <template #footer>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span style="font-size: 12px; color: #909399;">
            <span style="color: #f56c6c;">*</span> 为必填项
          </span>
          <div>
            <el-button @click="dialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="dialogSaving" @click="handleSaveProviderConfig">保存</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 添加供应商弹窗 -->
    <el-dialog v-model="addDialogVisible" title="添加短信供应商" width="600px">
      <div style="display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px;">
        <div
          v-for="t in templates"
          :key="t.id"
          class="template-card"
          @click="handleAddProvider(t)"
        >
          <strong style="font-size: 14px;">{{ t.name }}</strong>
          <p style="margin: 4px 0 0; font-size: 12px; color: #909399; line-height: 1.5;">{{ t.description }}</p>
          <div style="margin-top: 8px; font-size: 11px; color: #c0c4cc;">
            {{ t.fields?.filter(f => f.required).length || 0 }} 个必填项
          </div>
        </div>
      </div>
      <p style="margin: 16px 0 0; font-size: 12px; color: #909399; text-align: center;">
        添加后需配置密钥等信息才能使用。切换供应商需要有对应的后端 SmsClient 实现。
      </p>
    </el-dialog>
  </section>
</template>

<style scoped>
.sms-provider-card {
  background: #fff;
  border: 2px solid #e4e7ed;
  border-radius: 12px;
  padding: 20px;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.sms-provider-card:hover {
  border-color: #c0c4cc;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}
.sms-provider-card.active {
  border-color: #67c23a;
  box-shadow: 0 2px 12px rgba(103, 194, 58, 0.15);
}
.sms-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.template-card {
  padding: 16px;
  border: 2px solid #e4e7ed;
  border-radius: 10px;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s, transform 0.15s;
}
.template-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.15);
  transform: translateY(-2px);
}
</style>
