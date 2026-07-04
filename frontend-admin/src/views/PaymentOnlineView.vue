<template>
  <section class="payment-page">
    <el-alert
      type="info"
      show-icon
      :closable="false"
      title="这里先预留微信/支付宝 H5 支付配置。API 参数到位后，在这里填入并启用即可供用户端会员和代理套餐下单使用。"
    />

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>在线支付配置</span>
          <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
        </div>
      </template>

      <el-form v-loading="loading" :model="form" label-width="150px">
        <div class="provider-grid">
          <div class="provider-block">
            <h3>微信 H5 支付</h3>
            <el-form-item label="启用状态">
              <el-switch v-model="form.wechatH5Enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
            </el-form-item>
            <el-form-item label="AppID"><el-input v-model="form.wechatAppId" placeholder="微信支付 AppID" /></el-form-item>
            <el-form-item label="商户号"><el-input v-model="form.wechatMchId" placeholder="MCH_ID" /></el-form-item>
            <el-form-item label="API v3 密钥"><el-input v-model="form.wechatApiV3Key" show-password placeholder="留空则不修改已保存密钥" /></el-form-item>
            <el-form-item label="商户私钥路径"><el-input v-model="form.wechatPrivateKeyPath" placeholder="apiclient_key.pem 路径" /></el-form-item>
            <el-form-item label="回调地址"><el-input v-model="form.wechatNotifyUrl" placeholder="https://域名/api/payment/wechat/h5/notify" /></el-form-item>
          </div>

          <div class="provider-block">
            <h3>支付宝 H5 支付</h3>
            <el-form-item label="启用状态">
              <el-switch v-model="form.alipayH5Enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
            </el-form-item>
            <el-form-item label="AppID"><el-input v-model="form.alipayAppId" placeholder="支付宝 AppID" /></el-form-item>
            <el-form-item label="网关地址"><el-input v-model="form.alipayGatewayUrl" placeholder="https://openapi.alipay.com/gateway.do" /></el-form-item>
            <el-form-item label="应用私钥"><el-input v-model="form.alipayPrivateKey" type="textarea" :rows="4" placeholder="留空则不修改已保存私钥" /></el-form-item>
            <el-form-item label="支付宝公钥"><el-input v-model="form.alipayPublicKey" type="textarea" :rows="4" placeholder="留空则不修改已保存公钥" /></el-form-item>
            <el-form-item label="回调地址"><el-input v-model="form.alipayNotifyUrl" placeholder="https://域名/api/payment/alipay/h5/notify" /></el-form-item>
          </div>
        </div>
      </el-form>
    </el-card>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { getPaymentConfig, updatePaymentConfig, type AdminPaymentConfig } from '@/api/admin';

const loading = ref(false);
const saving = ref(false);

const form = reactive<AdminPaymentConfig>({
  wechatH5Enabled: 0,
  wechatAppId: '',
  wechatMchId: '',
  wechatNotifyUrl: '',
  wechatPrivateKeyPath: '',
  wechatApiV3Key: '',
  alipayH5Enabled: 0,
  alipayAppId: '',
  alipayGatewayUrl: 'https://openapi.alipay.com/gateway.do',
  alipayNotifyUrl: '',
  alipayPrivateKey: '',
  alipayPublicKey: ''
});

onMounted(load);

async function load() {
  loading.value = true;
  try {
    const result = await getPaymentConfig();
    Object.assign(form, result.data);
  } finally {
    loading.value = false;
  }
}

async function save() {
  saving.value = true;
  try {
    const result = await updatePaymentConfig({ ...form });
    Object.assign(form, result.data);
    ElMessage.success('支付配置已保存');
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.payment-page {
  display: grid;
  gap: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.provider-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(420px, 1fr));
  gap: 24px;
}

.provider-block {
  min-width: 0;
  padding: 4px 0;
}

.provider-block h3 {
  margin: 0 0 18px;
  color: #0f172a;
}
</style>
