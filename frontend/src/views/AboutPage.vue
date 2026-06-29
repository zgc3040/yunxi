<script setup>
import '../css/about.css'
import { useRouter } from 'vue-router'

const router = useRouter()

function goBack() {
  router.push({ name: 'settings' })
}

const links = [
  { label: '常见问题', to: '/faq' },
  { label: '安全性合规', to: '/security' },
  { label: '用户协议', to: '/terms' },
  { label: '隐私政策', to: '/privacy' },
  { label: '用户须知', to: '/notice' },
  { label: '联系我们', to: '/contact' },
]

const appVersion = __APP_VERSION__
</script>

<template>
  <main class="app-page about-page">
    <button class="about-back" type="button" @click="goBack">‹</button>

    <section class="about-content">
      <h1 class="about-title">TheOnly</h1>
    </section>

    <nav class="about-links">
      <router-link
        v-for="link in links"
        :key="link.to"
        :to="link.to"
        class="about-link-item"
      >
        <span>{{ link.label }}</span>
        <span class="about-link-arrow">›</span>
      </router-link>
    </nav>

    <section class="about-footer">
      <p class="about-desc">
        基于微信的 AI 角色陪伴应用<br>
        创建有名字、人设、记忆和边界的专属角色<br>
        扫码绑定后直接在微信里聊天
      </p>
      <p class="about-version">v{{ appVersion }}</p>
    </section>
  </main>
</template>
