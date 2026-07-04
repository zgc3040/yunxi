<template>
  <main class="login-page">
    <section class="login-panel">
      <div class="login-copy">
        <span>YUNXI AI ADMIN</span>
        <h1>云羲AI 管理后台</h1>
        <p>管理用户、工具、模板和生成记录。</p>
      </div>

      <el-form class="login-form" :model="form" label-position="top" @submit.prevent="handleLogin">
        <el-form-item label="管理员账号">
          <el-input v-model.trim="form.username" size="large" placeholder="admin" />
        </el-form-item>
        <el-form-item label="管理员密码">
          <el-input v-model="form.password" size="large" type="password" show-password placeholder="Admin@123" />
        </el-form-item>
        <el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false" />
        <el-button class="login-button" size="large" type="primary" :loading="loading" @click="handleLogin">
          登录后台
        </el-button>
      </el-form>
    </section>
  </main>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { login } from '@/api/admin';
import { useAdminAuthStore } from '@/stores/auth';

const router = useRouter();
const authStore = useAdminAuthStore();
const loading = ref(false);
const errorMessage = ref('');
const form = reactive({
  username: 'admin',
  password: 'Admin@123'
});

async function handleLogin() {
  if (!form.username || !form.password) {
    errorMessage.value = '请输入管理员账号和密码';
    return;
  }
  loading.value = true;
  errorMessage.value = '';
  try {
    const result = await login(form);
    authStore.setSession(result.data.token, result.data.username);
    router.replace('/dashboard');
  } catch (error) {
    errorMessage.value = resolveErrorMessage(error, '登录失败');
  } finally {
    loading.value = false;
  }
}

function resolveErrorMessage(error: unknown, fallback: string) {
  if (typeof error === 'object' && error && 'message' in error) {
    return (error as { message?: string }).message || fallback;
  }
  return fallback;
}
</script>

