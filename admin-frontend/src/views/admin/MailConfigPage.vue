<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const form = reactive({ host: '', port: '465', username: '', password: '', fromName: '', sslEnabled: 'true' })

async function loadConfig() {
  loading.value = true
  try {
    const response = await fetchPlatformConfigs('mail')
    for (const item of response.data) form[item.configKey] = item.configValue || ''
  } catch (error) {
    ElMessage.error(resolveApiError(error, '邮件配置加载失败'))
  } finally {
    loading.value = false
  }
}

async function saveConfig() {
  loading.value = true
  try {
    await savePlatformConfigs('mail', Object.entries(form).map(([configKey, configValue]) => ({ configKey, configValue })))
    ElMessage.success('邮件配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    loading.value = false
  }
}

onMounted(loadConfig)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Mail Config</p>
        <h2>自动发件邮箱</h2>
      </div>
      <el-button type="primary" :loading="loading" @click="saveConfig">保存配置</el-button>
    </div>

    <div class="payment-config-card">
      <div class="payment-config-header">
        <div>
          <h3>邮件服务</h3>
          <p>配置 SMTP 发件邮箱参数</p>
        </div>
      </div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="SMTP 地址"><el-input v-model="form.host" placeholder="smtp.example.com" /></el-form-item>
            <el-form-item label="端口"><el-input v-model="form.port" placeholder="465" /></el-form-item>
            <el-form-item label="邮箱账号"><el-input v-model="form.username" placeholder="noreply@example.com" /></el-form-item>
            <el-form-item label="授权码"><el-input v-model="form.password" type="password" show-password placeholder="请输入授权码" /></el-form-item>
            <el-form-item label="发件名称"><el-input v-model="form.fromName" placeholder="TheOnly" /></el-form-item>
            <el-form-item label="SSL">
              <el-select v-model="form.sslEnabled" style="width: 100%">
                <el-option label="开启" value="true" />
                <el-option label="关闭" value="false" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>
  </section>
</template>
