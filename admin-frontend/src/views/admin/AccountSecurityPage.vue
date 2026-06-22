<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { updateAdminAccountSecurity } from '../../api/adminAuth'
import { useAdminAuthStore } from '../../stores/adminAuth'
import { resolveApiError } from '../../api/http'

const authStore = useAdminAuthStore()
const router = useRouter()
const loading = ref(false)
const formRef = ref(null)
const form = reactive({
  username: authStore.user?.username || 'admin',
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const rules = {
  username: [
    { required: true, message: '请输入管理员账号', trigger: 'blur' },
    { min: 3, max: 32, message: '账号长度需为 3-32 位', trigger: 'blur' },
  ],
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [
    {
      validator: (_rule, value, callback) => {
        if (!value) {
          callback()
          return
        }
        if (value.length < 6 || value.length > 32) {
          callback(new Error('新密码长度需为 6-32 位'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  confirmPassword: [
    {
      validator: (_rule, value, callback) => {
        if (!form.newPassword && !value) {
          callback()
          return
        }
        if (value !== form.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

async function saveAccountSecurity() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await updateAdminAccountSecurity({
      username: form.username.trim(),
      oldPassword: form.oldPassword,
      newPassword: form.newPassword,
      confirmPassword: form.confirmPassword,
    })
    authStore.clearSession()
    form.oldPassword = ''
    form.newPassword = ''
    form.confirmPassword = ''
    ElMessage.success('账号安全信息已保存，请重新登录')
    await router.replace({ name: 'login' })
  } catch (error) {
    ElMessage.error(resolveApiError(error, '保存失败'))
  } finally {
    loading.value = false
  }
}

</script>

<template>
  <section class="table-section account-security-section">
    <div class="table-header">
      <div>
        <p class="eyebrow">Account Security</p>
        <h2>账号安全</h2>
        <span>修改管理员登录账号和密码，保存前需要验证旧密码。</span>
      </div>
      <el-button type="primary" :loading="loading" @click="saveAccountSecurity">保存修改</el-button>
    </div>

    <el-form
      ref="formRef"
      class="payment-provider-form"
      :model="form"
      :rules="rules"
      label-width="130px"
    >
      <el-form-item label="管理员账号" prop="username">
        <el-input v-model="form.username" maxlength="32" placeholder="请输入管理员账号" />
      </el-form-item>
      <el-form-item label="旧密码" prop="oldPassword">
        <el-input v-model="form.oldPassword" type="password" show-password placeholder="请输入当前密码" />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input
          v-model="form.newPassword"
          type="password"
          show-password
          placeholder="不修改密码可留空"
        />
      </el-form-item>
      <el-form-item label="确认新密码" prop="confirmPassword">
        <el-input
          v-model="form.confirmPassword"
          type="password"
          show-password
          placeholder="再次输入新密码"
        />
      </el-form-item>
    </el-form>
  </section>
</template>
