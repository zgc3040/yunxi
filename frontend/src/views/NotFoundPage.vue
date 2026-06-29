<script setup>
import '../css/not-found.css'
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.push({ name: 'home' })
}
</script>

<template>
  <main class="not-found-page mobile-shell">
    <div class="not-found-content">
      <div class="not-found-code">404</div>
      <h1>页面不存在</h1>
      <p>您访问的页面不存在或已被移除</p>
      <button class="not-found-btn" type="button" @click="goHome">
        返回首页
      </button>
    </div>
  </main>
</template>
