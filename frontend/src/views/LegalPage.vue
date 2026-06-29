<script setup>
import '../css/legal.css'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchPublicContent } from '../api/content'
import { resolveApiError } from '../api/http'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const content = ref({ title: '', content: '' })
const contentTypeMap = { privacy: 'privacy', terms: 'terms', security: 'security', faq: 'faq', notice: 'notice' }
const contentType = computed(() => contentTypeMap[route.name] || route.name)

async function loadContent() {
  loading.value = true
  try {
    const response = await fetchPublicContent(contentType.value)
    content.value = response.data
  } catch (error) {
    ElMessage.error(resolveApiError(error, '内容加载失败'))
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

onMounted(loadContent)
watch(contentType, loadContent)
</script>

<template>
  <main class="legal-page mobile-shell">
    <button class="legal-back-button" aria-label="返回" type="button" @click="goBack">
      <el-icon><ArrowLeft /></el-icon>
    </button>
    <article class="legal-card">
      <h1>{{ content.title }}</h1>
      <div class="legal-content" v-html="content.content"></div>
    </article>
  </main>
</template>
