<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const form = reactive({
  enabled: 'true',
  provider: 'aliyun',
  endpoint: 'https://dypnsapi.aliyuncs.com/',
  accessKeyId: '',
  accessKeySecret: '',
  schemeName: '',
  countryCode: '86',
  signName: '',
  defaultTemplateCode: '',
  loginTemplateCode: '',
  changePhoneTemplateCode: '',
  resetPasswordTemplateCode: '',
  bindNewPhoneTemplateCode: '',
  verifyBindPhoneTemplateCode: '',
  codeExpireMinutes: 5,
  codeLength: '6',
  intervalSeconds: '60',
})

async function loadConfig() {
  loading.value = true
  try {
    const response = await fetchPlatformConfigs('sms')
    for (const item of response.data) {
      if (item.configKey === 'accessKeySecret' && item.configValue) {
        form.accessKeySecret = ''
      } else if (item.configKey in form) {
        form[item.configKey] = item.configValue || ''
      } else if (item.configKey === 'accessKey') {
        form.accessKeyId = item.configValue || ''
      } else if (item.configKey === 'accessSecret' && item.configValue) {
        form.accessKeySecret = ''
      } else if (item.configKey === 'templateCode') {
        form.defaultTemplateCode = item.configValue || ''
      } else if (item.configKey === 'expireSeconds') {
        form.codeExpireMinutes = Math.round(parseInt(item.configValue || '300', 10) / 60) || 5
      }
    }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '短信配置加载失败'))
  } finally {
    loading.value = false
  }
}

async function saveConfig() {
  loading.value = true
  try {
    const payload = Object.entries(form).map(([configKey, configValue]) => {
      if (configKey === 'codeExpireMinutes') return { configKey: 'expireSeconds', configValue: String(configValue * 60) }
      return { configKey, configValue }
    })
    await savePlatformConfigs('sms', payload)
    ElMessage.success('短信配置已保存')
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
        <p class="eyebrow">SMS Config</p>
        <h2>手机验证码 API 配置</h2>
      </div>
      <el-button type="primary" :loading="loading" @click="saveConfig">保存配置</el-button>
    </div>

    <div class="payment-config-card">
      <div class="payment-config-header">
        <div>
          <h3>短信服务</h3>
          <p>配置短信验证码供应商和参数</p>
        </div>
        <el-switch v-model="form.enabled" active-value="true" inactive-value="false" active-text="已启用" inactive-text="已禁用" />
      </div>
      <div class="payment-config-body">
        <el-form label-width="120px">
          <div class="payment-form-grid">
            <el-form-item label="短信供应商">
              <el-select v-model="form.provider" style="width: 100%">
                <el-option label="阿里云号码认证" value="aliyun" />
                <el-option label="Mock 调试" value="mock" />
              </el-select>
            </el-form-item>
            <el-form-item label="接口地址">
              <el-input v-model="form.endpoint" placeholder="https://dypnsapi.aliyuncs.com/" />
            </el-form-item>
            <el-form-item label="AccessKey ID">
              <el-input v-model="form.accessKeyId" placeholder="请输入AccessKey ID" />
            </el-form-item>
            <el-form-item label="AccessKey Secret">
              <el-input
                v-model="form.accessKeySecret"
                type="password"
                show-password
                placeholder="已配置，留空不修改"
              />
            </el-form-item>
            <el-form-item label="方案名称">
              <el-input v-model="form.schemeName" placeholder="留空使用默认方案" />
            </el-form-item>
            <el-form-item label="国家码">
              <el-input v-model="form.countryCode" placeholder="86" />
            </el-form-item>
            <el-form-item label="短信签名">
              <el-input v-model="form.signName" placeholder="号码认证控制台赠送签名" />
            </el-form-item>
            <el-form-item label="默认模板编号">
              <el-input v-model="form.defaultTemplateCode" placeholder="例如：100001" />
            </el-form-item>
          </div>

          <el-divider content-position="left">场景模板</el-divider>

          <div class="payment-form-grid">
            <el-form-item label="登录/注册模板">
              <el-input v-model="form.loginTemplateCode" placeholder="留空使用默认模板" />
            </el-form-item>
            <el-form-item label="修改绑定手机号">
              <el-input v-model="form.changePhoneTemplateCode" placeholder="留空使用默认模板" />
            </el-form-item>
            <el-form-item label="重置密码模板">
              <el-input v-model="form.resetPasswordTemplateCode" placeholder="留空使用默认模板" />
            </el-form-item>
            <el-form-item label="绑定新手机号">
              <el-input v-model="form.bindNewPhoneTemplateCode" placeholder="留空使用默认模板" />
            </el-form-item>
            <el-form-item label="验证绑定手机号">
              <el-input v-model="form.verifyBindPhoneTemplateCode" placeholder="留空使用默认模板" />
            </el-form-item>
          </div>

          <el-divider content-position="left">验证码参数</el-divider>

          <div class="payment-form-grid">
            <el-form-item label="验证码有效期">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="form.codeExpireMinutes" :min="1" :max="30" :step="1" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">分钟</span>
              </div>
            </el-form-item>
            <el-form-item label="验证码长度">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="form.codeLength" :min="4" :max="8" :step="1" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">位</span>
              </div>
            </el-form-item>
            <el-form-item label="发送间隔">
              <div style="display: flex; align-items: center; gap: 8px">
                <el-input-number v-model="form.intervalSeconds" :min="1" :max="600" :step="10" controls-position="right" />
                <span style="color: #909399; font-size: 13px; white-space: nowrap">秒</span>
              </div>
            </el-form-item>
          </div>
        </el-form>
      </div>
    </div>
  </section>
</template>
