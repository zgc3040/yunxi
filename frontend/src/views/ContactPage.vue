<script setup>
import '../css/contact.css'
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { fetchCustomerService } from '../api/content'
import { resolveApiError } from '../api/http'

const router = useRouter()
const loading = ref(false)
const info = ref({
  title: '联系客服',
  description: '如有问题请联系客服获取帮助。',
  qrcodeUrl: '',
  wechat: '',
  phone: '',
  email: '',
})

async function loadInfo() {
  loading.value = true
  try {
    const response = await fetchCustomerService()
    info.value = { ...info.value, ...response.data }
  } catch (error) {
    ElMessage.error(resolveApiError(error, '客服信息加载失败'))
  } finally {
    loading.value = false
  }
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push({ name: 'home' })
}

onMounted(loadInfo)
</script>

<template>
  <main class="app-page contact-page mobile-shell">
    <button class="contact-back" type="button" @click="goBack">
      <el-icon><ArrowLeft /></el-icon>
    </button>

    <section class="contact-card">
      <h1>{{ info.title }}</h1>
      <p class="contact-desc">{{ info.description }}</p>

      <div v-if="info.qrcodeUrl" class="contact-qrcode">
        <img :src="info.qrcodeUrl" alt="客服二维码" />
        <span>长按或扫码添加客服</span>
      </div>

      <div class="contact-info-list">
        <div v-if="info.wechat" class="contact-info-item">
          <span class="contact-info-label">客服微信</span>
          <span class="contact-info-value">{{ info.wechat }}</span>
        </div>
        <div v-if="info.phone" class="contact-info-item">
          <span class="contact-info-label">客服电话</span>
          <span class="contact-info-value">{{ info.phone }}</span>
        </div>
        <div v-if="info.email" class="contact-info-item">
          <span class="contact-info-label">客服邮箱</span>
          <span class="contact-info-value">{{ info.email }}</span>
        </div>
      </div>

      <p v-if="!info.qrcodeUrl && !info.wechat && !info.phone && !info.email" class="contact-empty">
        客服信息正在配置中，请稍后再查看。
      </p>
    </section>
  </main>
</template>
