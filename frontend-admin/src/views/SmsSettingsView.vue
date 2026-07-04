<template>
  <section class="sms-page">
    <el-alert
      type="info"
      show-icon
      :closable="false"
      title="这里用于配置手机验证码短信 API。不同业务场景会自动选择对应模板 Code，没有单独配置时会使用默认模板编号。"
    />

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>手机验证码 API 配置</span>
          <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
        </div>
      </template>

      <el-form v-loading="loading" :model="form" label-width="150px" class="sms-form">
        <el-form-item label="启用状态">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>

        <el-form-item label="短信供应商">
          <el-select v-model="form.provider" clearable filterable allow-create placeholder="选择或输入供应商">
            <el-option label="阿里云号码认证" value="ALIYUN_DYPNS" />
            <el-option label="阿里云短信" value="ALIYUN" />
            <el-option label="腾讯云短信" value="TENCENT" />
            <el-option label="华为云短信" value="HUAWEI" />
            <el-option label="自定义 HTTP" value="CUSTOM_HTTP" />
          </el-select>
        </el-form-item>

        <el-form-item label="接口地址">
          <el-input v-model="form.endpoint" placeholder="供应商 API Endpoint 或自定义短信接口 URL" />
        </el-form-item>

        <el-form-item label="AccessKey ID">
          <el-input v-model="form.accessKeyId" placeholder="短信服务 AccessKey ID" />
        </el-form-item>

        <el-form-item label="AccessKey Secret">
          <el-input
            v-model="form.accessKeySecret"
            show-password
            autocomplete="new-password"
            :placeholder="secretPlaceholder"
          />
        </el-form-item>

        <el-form-item label="短信签名">
          <el-input v-model="form.signName" placeholder="例如 云羲AI" />
        </el-form-item>

        <el-form-item label="默认模板编号">
          <el-input v-model="form.templateCode" placeholder="未匹配场景时使用的模板 Code/ID" />
        </el-form-item>

        <el-divider content-position="left">场景模板</el-divider>

        <el-form-item label="登录/注册模板">
          <el-input v-model="form.loginTemplateCode" placeholder="100001" />
        </el-form-item>

        <el-form-item label="修改绑定手机号">
          <el-input v-model="form.changeMobileTemplateCode" placeholder="100002" />
        </el-form-item>

        <el-form-item label="重置密码模板">
          <el-input v-model="form.resetPasswordTemplateCode" placeholder="100003" />
        </el-form-item>

        <el-form-item label="绑定新手机号">
          <el-input v-model="form.bindMobileTemplateCode" placeholder="100004" />
        </el-form-item>

        <el-form-item label="验证绑定手机号">
          <el-input v-model="form.verifyMobileTemplateCode" placeholder="100005" />
        </el-form-item>

        <el-form-item label="验证码有效期">
          <el-input-number v-model="form.codeExpireMinutes" :min="1" :max="60" controls-position="right" />
          <span class="suffix-text">分钟</span>
        </el-form-item>
      </el-form>
    </el-card>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { getSmsConfig, updateSmsConfig, type AdminSmsConfig } from '@/api/admin';

const loading = ref(false);
const saving = ref(false);
const secretConfigured = ref(false);

const form = reactive<AdminSmsConfig>({
  enabled: 0,
  provider: 'ALIYUN_DYPNS',
  endpoint: 'https://dypnsapi.aliyuncs.com/',
  accessKeyId: '',
  accessKeySecret: '',
  signName: '速通互联验证码',
  templateCode: '100001',
  loginTemplateCode: '100001',
  changeMobileTemplateCode: '100002',
  resetPasswordTemplateCode: '100003',
  bindMobileTemplateCode: '100004',
  verifyMobileTemplateCode: '100005',
  codeExpireMinutes: 5
});

const secretPlaceholder = computed(() => secretConfigured.value ? '已配置，留空不修改' : '请输入 AccessKey Secret');

onMounted(load);

async function load() {
  loading.value = true;
  try {
    const result = await getSmsConfig();
    Object.assign(form, result.data, { accessKeySecret: '' });
    secretConfigured.value = !!result.data.accessKeySecretConfigured;
  } finally {
    loading.value = false;
  }
}

async function save() {
  saving.value = true;
  try {
    const result = await updateSmsConfig({ ...form });
    Object.assign(form, result.data, { accessKeySecret: '' });
    secretConfigured.value = !!result.data.accessKeySecretConfigured;
    ElMessage.success('短信配置已保存');
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.sms-page {
  display: grid;
  gap: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sms-form {
  max-width: 760px;
}

.suffix-text {
  margin-left: 10px;
  color: #64748b;
}
</style>
