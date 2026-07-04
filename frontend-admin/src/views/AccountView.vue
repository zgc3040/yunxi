<template>
  <div class="account-page">
  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>账号设置</span>
      </div>
    </template>

    <el-form class="account-form" :model="form" label-width="120px">
      <el-form-item label="管理员账号">
        <el-input v-model="form.username" />
      </el-form-item>
      <el-form-item label="原密码">
        <el-input v-model="form.oldPassword" type="password" show-password placeholder="修改密码时填写" />
      </el-form-item>
      <el-form-item label="新密码">
        <el-input v-model="form.newPassword" type="password" show-password placeholder="留空则不修改密码" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
      </el-form-item>
    </el-form>
  </el-card>

  <el-card shadow="never">
    <template #header>
      <div class="table-header">
        <span>登录方式设置</span>
      </div>
    </template>

    <el-form class="account-form" label-width="120px">
      <el-form-item label="账号登录">
        <el-switch
          v-model="loginMethodForm.passwordLoginEnabled"
          :loading="savingLoginMethods"
          active-text="启用"
          inactive-text="停用"
          @change="saveLoginMethods"
        />
      </el-form-item>
      <el-form-item label="手机验证码登录">
        <el-switch
          v-model="loginMethodForm.mobileLoginEnabled"
          :loading="savingLoginMethods"
          active-text="启用"
          inactive-text="停用"
          @change="saveLoginMethods"
        />
      </el-form-item>
      <el-form-item label="微信登录">
        <el-switch
          v-model="loginMethodForm.wechatLoginEnabled"
          :loading="savingLoginMethods"
          active-text="启用"
          inactive-text="停用"
          @change="saveLoginMethods"
        />
      </el-form-item>
    </el-form>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import {
  getAdminProfile,
  getUiIconConfig,
  updateAdminProfile,
  updateUiIconConfig,
  type AdminUiIconConfig
} from '@/api/admin';
import { useAdminAuthStore } from '@/stores/auth';

const authStore = useAdminAuthStore();
const saving = ref(false);
const savingLoginMethods = ref(false);
const uiIconConfig = ref<AdminUiIconConfig | null>(null);
const form = reactive({
  username: '',
  oldPassword: '',
  newPassword: ''
});
const loginMethodForm = reactive({
  passwordLoginEnabled: true,
  mobileLoginEnabled: true,
  wechatLoginEnabled: true
});

onMounted(async () => {
  try {
    const [result] = await Promise.all([getAdminProfile(), loadLoginMethods()]);
    form.username = result.data.username;
  } catch (err: any) {
    ElMessage.error(err?.message || '加载账号信息失败');
  }
});

async function save() {
  saving.value = true;
  try {
    const result = await updateAdminProfile(form);
    authStore.setSession(authStore.token, result.data.username);
    form.oldPassword = '';
    form.newPassword = '';
    ElMessage.success('管理员账号已更新');
  } catch (err: any) {
    ElMessage.error(err?.message || '保存失败');
  } finally {
    saving.value = false;
  }
}

async function loadLoginMethods() {
  const result = await getUiIconConfig();
  uiIconConfig.value = result.data;
  loginMethodForm.passwordLoginEnabled = result.data.passwordLoginEnabled !== false;
  loginMethodForm.mobileLoginEnabled = result.data.mobileLoginEnabled !== false;
  loginMethodForm.wechatLoginEnabled = result.data.wechatLoginEnabled !== false;
}

async function saveLoginMethods() {
  if (!uiIconConfig.value) {
    await loadLoginMethods();
  }
  if (!uiIconConfig.value) {
    return;
  }
  savingLoginMethods.value = true;
  try {
    const result = await updateUiIconConfig({
      ...uiIconConfig.value,
      passwordLoginEnabled: loginMethodForm.passwordLoginEnabled,
      mobileLoginEnabled: loginMethodForm.mobileLoginEnabled,
      wechatLoginEnabled: loginMethodForm.wechatLoginEnabled
    });
    uiIconConfig.value = result.data;
    ElMessage.success('登录方式已保存');
  } catch (err: any) {
    ElMessage.error(err?.message || '保存登录方式失败');
    // 失败时回滚到服务端最新值，避免开关状态与后端不一致
    await loadLoginMethods();
  } finally {
    savingLoginMethods.value = false;
  }
}
</script>

<style scoped>
.account-page {
  display: grid;
  gap: 18px;
}

.account-form {
  max-width: 560px;
}
</style>
