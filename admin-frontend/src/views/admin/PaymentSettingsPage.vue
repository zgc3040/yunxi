<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchPlatformConfigs, savePlatformConfigs } from '../../api/adminPlatform'
import { resolveApiError } from '../../api/http'

const loading = ref(false)
const form = reactive({
  wechatEnabled: 'false',
  wechatIconUrl: '',
  wxpayAppId: '',
  wxpayMchId: '',
  wxpayPrivateKey: '',
  wxpayMerchantSerialNumber: '',
  wxpayApiV3Key: '',
  wxpayNotifyUrl: '',
  alipayEnabled: 'false',
  alipayIconUrl: '',
  alipayAppId: '',
  alipayPrivateKey: '',
  alipayAlipayPublicKey: '',
  alipayNotifyUrl: '',
  alipayReturnUrl: '',
  alipaySellerId: '',
})

const secretFields = new Set(['wxpayPrivateKey', 'wxpayApiV3Key', 'alipayPrivateKey', 'alipayAlipayPublicKey'])
const configuredSecrets = ref(new Set())

const wechatConfigured = computed(() =>
  ['wxpayAppId', 'wxpayMchId', 'wxpayMerchantSerialNumber'].every(k => form[k]?.trim())
  && (configuredSecrets.value.has('wxpayPrivateKey') || form.wxpayPrivateKey?.trim())
  && (configuredSecrets.value.has('wxpayApiV3Key') || form.wxpayApiV3Key?.trim())
)
const alipayConfigured = computed(() =>
  ['alipayAppId'].every(k => form[k]?.trim())
  && (configuredSecrets.value.has('alipayPrivateKey') || form.alipayPrivateKey?.trim())
  && (configuredSecrets.value.has('alipayAlipayPublicKey') || form.alipayAlipayPublicKey?.trim())
)

async function loadConfig() {
  loading.value = true
  try {
    const response = await fetchPlatformConfigs('payment')
    for (const item of response.data) {
      if (secretFields.has(item.configKey) && item.configured) {
        configuredSecrets.value.add(item.configKey)
      }
      if (Object.hasOwn(form, item.configKey)) form[item.configKey] = item.configValue || ''
    }
    form.wxpayAppId ||= response.data.find(item => item.configKey === 'wechatAppId')?.configValue || ''
    form.wxpayMchId ||= response.data.find(item => item.configKey === 'wechatMchId')?.configValue || ''
    form.wxpayNotifyUrl ||= response.data.find(item => item.configKey === 'wechatNotifyUrl')?.configValue || ''
    form.alipayAlipayPublicKey ||= response.data.find(item => item.configKey === 'alipayPublicKey')?.configValue || ''
  } catch (error) {
    ElMessage.error(resolveApiError(error, '支付配置加载失败'))
  } finally {
    loading.value = false
  }
}

async function saveConfig() {
  loading.value = true
  try {
    await savePlatformConfigs('payment', Object.entries(form).map(([configKey, configValue]) => ({ configKey, configValue })))
    ElMessage.success('支付配置已保存')
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    loading.value = false
  }
}

function handleIconUpload(key, file) {
  const rawFile = file?.raw || file
  if (!rawFile) return false
  if (!['image/png', 'image/jpeg', 'image/webp', 'image/gif'].includes(rawFile.type)) {
    ElMessage.warning('仅支持 PNG、JPEG、WebP 或 GIF 图片')
    return false
  }
  if (rawFile.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 2MB')
    return false
  }
  const reader = new FileReader()
  reader.onload = () => {
    form[key] = String(reader.result || '')
  }
  reader.readAsDataURL(rawFile)
  return false
}

function removeIcon(key) {
  form[key] = ''
}

onMounted(loadConfig)
</script>

<template>
  <section class="table-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Payment Settings</p>
        <h2>支付设置</h2>
      </div>
      <el-button type="primary" :loading="loading" @click="saveConfig">保存配置</el-button>
    </div>

    <div style="margin-bottom: 12px; padding: 12px 16px; background: #f0f9eb; border-radius: 8px; display: flex; flex-wrap: wrap; align-items: center; gap: 12px">
      <span style="color: #606266; font-weight: 500; white-space: nowrap">配置状态：</span>
      <div style="display: flex; align-items: center; gap: 8px">
        <span style="color: #606266; white-space: nowrap">微信支付</span>
        <el-tag :type="wechatConfigured ? 'success' : 'warning'" size="small">{{ wechatConfigured ? '已配置' : '未配置' }}</el-tag>
      </div>
      <div style="display: flex; align-items: center; gap: 8px">
        <span style="color: #606266; white-space: nowrap">支付宝</span>
        <el-tag :type="alipayConfigured ? 'success' : 'warning'" size="small">{{ alipayConfigured ? '已配置' : '未配置' }}</el-tag>
      </div>
      <span style="color: #909399; font-size: 12px">请确保所有必填项已填写，否则对应支付渠道将不可用</span>
    </div>

    <el-tabs class="payment-tabs">
      <el-tab-pane label="微信支付">
        <div class="payment-config-card">
          <div class="payment-config-header">
            <div>
              <h3>微信支付</h3>
              <p>配置微信支付相关参数</p>
            </div>
            <el-switch v-model="form.wechatEnabled" active-value="true" inactive-value="false" active-text="已启用" inactive-text="已禁用" />
          </div>
          <div class="payment-config-body">
            <el-form label-width="120px">
              <div class="payment-form-grid">
                <el-form-item label="微信图标">
                  <el-upload
                    :show-file-list="false"
                    :before-upload="(file) => handleIconUpload('wechatIconUrl', file)"
                    :auto-upload="false"
                    accept="image/*"
                    @change="(file) => handleIconUpload('wechatIconUrl', file)"
                  >
                    <div v-if="form.wechatIconUrl" class="payment-icon-preview">
                      <img :src="form.wechatIconUrl" alt="微信支付图标" />
                      <span class="payment-icon-mask" @click.stop="removeIcon('wechatIconUrl')">移除</span>
                    </div>
                    <div v-else class="payment-icon-trigger">
                      <span>+</span>
                      <em>点击上传</em>
                    </div>
                  </el-upload>
                </el-form-item>
                <el-form-item label="AppID"><el-input v-model="form.wxpayAppId" placeholder="wx..." /></el-form-item>
                <el-form-item label="商户号"><el-input v-model="form.wxpayMchId" placeholder="商户号" /></el-form-item>
                <el-form-item label="证书序列号"><el-input v-model="form.wxpayMerchantSerialNumber" placeholder="商户 API 证书序列号" /></el-form-item>
                <el-form-item label="API v3 密钥"><el-input v-model="form.wxpayApiV3Key" type="password" show-password :placeholder="configuredSecrets.has('wxpayApiV3Key') ? '已配置，留空不修改' : '32 位 API v3 密钥'" /></el-form-item>
                <el-form-item label="回调地址"><el-input v-model="form.wxpayNotifyUrl" placeholder="https://your-domain.com/api/payment/wxpay/notify" /></el-form-item>
              </div>
              <div class="payment-form-grid payment-form-grid-full">
                <el-form-item label="商户私钥"><el-input v-model="form.wxpayPrivateKey" type="textarea" :rows="5" :placeholder="configuredSecrets.has('wxpayPrivateKey') ? '已配置，留空不修改' : 'PEM 格式商户 API 私钥'" /></el-form-item>
              </div>
            </el-form>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="支付宝">
        <div class="payment-config-card">
          <div class="payment-config-header">
            <div>
              <h3>支付宝</h3>
              <p>配置支付宝相关参数</p>
            </div>
            <el-switch v-model="form.alipayEnabled" active-value="true" inactive-value="false" active-text="已启用" inactive-text="已禁用" />
          </div>
          <div class="payment-config-body">
            <el-form label-width="120px">
              <div class="payment-form-grid">
                <el-form-item label="支付宝图标">
                  <el-upload
                    :show-file-list="false"
                    :before-upload="(file) => handleIconUpload('alipayIconUrl', file)"
                    :auto-upload="false"
                    accept="image/*"
                    @change="(file) => handleIconUpload('alipayIconUrl', file)"
                  >
                    <div v-if="form.alipayIconUrl" class="payment-icon-preview">
                      <img :src="form.alipayIconUrl" alt="支付宝图标" />
                      <span class="payment-icon-mask" @click.stop="removeIcon('alipayIconUrl')">移除</span>
                    </div>
                    <div v-else class="payment-icon-trigger">
                      <span>+</span>
                      <em>点击上传</em>
                    </div>
                  </el-upload>
                </el-form-item>
                <el-form-item label="AppID"><el-input v-model="form.alipayAppId" placeholder="2021..." /></el-form-item>
                <el-form-item label="支付宝账号ID"><el-input v-model="form.alipaySellerId" placeholder="可选，用于校验回调卖家" /></el-form-item>
                <el-form-item label="异步回调"><el-input v-model="form.alipayNotifyUrl" placeholder="https://your-domain.com/api/payment/alipay/notify" /></el-form-item>
                <el-form-item label="同步返回"><el-input v-model="form.alipayReturnUrl" placeholder="https://your-domain.com/payment/result" /></el-form-item>
              </div>
              <div class="payment-form-grid payment-form-grid-full">
                <el-form-item label="应用私钥">
                  <el-input v-model="form.alipayPrivateKey" type="textarea" :rows="4" :placeholder="configuredSecrets.has('alipayPrivateKey') ? '已配置，留空不修改' : 'RSA2 应用私钥'" />
                </el-form-item>
                <el-form-item label="支付宝公钥">
                  <el-input v-model="form.alipayAlipayPublicKey" type="textarea" :rows="4" :placeholder="configuredSecrets.has('alipayAlipayPublicKey') ? '已配置，留空不修改' : 'RSA2 支付宝公钥'" />
                </el-form-item>
              </div>
            </el-form>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </section>
</template>
