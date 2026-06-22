<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminLogin } from '../api/adminAuth'
import { resolveApiError } from '../api/http'
import { useAdminAuthStore } from '../stores/adminAuth'

const router = useRouter()
const route = useRoute()
const authStore = useAdminAuthStore()
const username = ref('')
const password = ref('')
const loading = ref(false)

async function handleLogin() {
  if (!username.value || !password.value) {
    ElMessage.warning('请输入管理员账号和密码')
    return
  }
  loading.value = true
  try {
    const response = await adminLogin(username.value, password.value)
    authStore.setSession(null, response.data.user)
    ElMessage.success('管理员登录成功')
    router.replace(resolveSafeRedirect(route.query.redirect))
  } catch (error) {
    ElMessage.error(resolveApiError(error, '管理员登录失败'))
  } finally {
    loading.value = false
  }
}

function resolveSafeRedirect(value) {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//')
    ? value
    : '/dashboard'
}
</script>

<template>
  <main class="login-page">
    <section class="login-copy">
      <p class="eyebrow">Admin Console</p>
      <h1>TheOnly 平台管理</h1>
      <p>管理角色、用户角色、用户额度和微信 iLink 消息日志。</p>
    </section>

    <section class="login-card">
      <h2>管理员登录</h2>
      <el-input v-model="username" size="large" placeholder="账号" />
      <el-input
        v-model="password"
        size="large"
        type="password"
        show-password
        placeholder="密码"
        @keyup.enter="handleLogin"
      />
      <el-button type="primary" size="large" :loading="loading" @click="handleLogin">
        登录后台
      </el-button>
    </section>
  </main>
</template>
