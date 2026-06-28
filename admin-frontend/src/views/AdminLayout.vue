<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminLogout } from '../api/adminAuth'
import { useAdminAuthStore } from '../stores/adminAuth'

const route = useRoute()
const router = useRouter()
const authStore = useAdminAuthStore()
const userFrontendUrl = resolveHttpUrl(import.meta.env.VITE_USER_FRONTEND_URL || 'http://127.0.0.1:5173')

const openMenuKey = ref('')

const menuGroups = [
  {
    key: 'content',
    title: '内容管理',
    items: [
      { name: 'admin.contentConfig', label: '内容配置', icon: 'doc' },
      { name: 'admin.homeCards', label: '首页卡片', icon: 'card' },
      { name: 'admin.stickers', label: '表情包管理', icon: 'sticker' },
      { name: 'admin.announcements', label: '公告管理', icon: 'megaphone' },
      { name: 'admin.contentAudit', label: '内容审核', icon: 'shield' },
      { name: 'admin.activeMessageConfig', label: '主动消息配置', icon: 'bell' },
    ],
  },
  {
    key: 'platform',
    title: '平台设置',
    items: [
      { name: 'admin.models', label: '模型管理', icon: 'cpu' },
      { name: 'admin.roles', label: '角色管理', icon: 'users' },
      { name: 'admin.mailConfig', label: '邮件配置', icon: 'mail' },
      { name: 'admin.smsConfig', label: '短信配置', icon: 'phone' },
    ],
  },
  {
    key: 'user',
    title: '用户运营',
    items: [
      { name: 'admin.userManagement', label: '用户管理', icon: 'user' },
      { name: 'admin.plans', label: '套餐管理', icon: 'plan' },
    ],
  },
  {
    key: 'payment',
    title: '支付管理',
    items: [
      { name: 'admin.paymentSettings', label: '支付设置', icon: 'wallet' },
      { name: 'admin.orders', label: '订单管理', icon: 'order' },
    ],
  },
  {
    key: 'monitor',
    title: '运行监控',
    items: [
      { name: 'admin.chatMonitor', label: '实时监控', icon: 'monitor' },
      { name: 'admin.ipBans', label: 'IP 封禁管理', icon: 'ban' },
    ],
  },
  {
    key: 'logs',
    title: '日志查询',
    items: [
      { name: 'admin.quotaAdjustLogs', label: '额度调整日志', icon: 'adjust' },
      { name: 'admin.quotaDeductLogs', label: '额度扣减日志', icon: 'deduct' },
      { name: 'admin.errorLogs', label: '错误日志', icon: 'error' },
    ],
  },
]

const iconPaths = {
  doc: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8 M10 9H8',
  card: 'M3 3h18a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H3a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z M3 9h18 M9 21V9',
  sticker: 'M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z M8 14s1.5 2 4 2 4-2 4-2 M9 9h.01 M15 9h.01',
  megaphone: 'M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z',
  shield: 'M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z',
  cpu: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M9 9h6v6H9z M9 1v3 M15 1v3 M9 20v3 M15 20v3 M20 9h3 M20 14h3 M1 9h3 M1 14h3',
  users: 'M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M23 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75',
  mail: 'M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z M22 6l-10 7L2 6',
  phone: 'M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z',
  bell: 'M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9 M13.73 21a2 2 0 0 1-3.46 0',
  user: 'M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2 M12 3a4 4 0 1 0 0 8 4 4 0 0 0 0-8z',
  plan: 'M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z M3 6h18 M16 10a4 4 0 0 1-8 0',
  wallet: 'M21 12V7H5a2 2 0 0 1 0-4h14v4 M3 5v14a2 2 0 0 0 2 2h16v-5 M18 12a2 2 0 0 0 0 4h4v-4z',
  order: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8 M10 9H8',
  adjust: 'M12 20V10 M18 20V4 M6 20v-4',
  deduct: 'M12 2v20 M2 12h20',
  monitor: 'M22 12h-4l-3 9L9 3l-3 9H2',
  error: 'M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z M12 9v4 M12 17h.01',
  dashboard: 'M3 3h7v9H3zM14 3h7v5h-7zM14 12h7v9h-7zM3 16h7v5H3z',
  lock: 'M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z M8 11V7a4 4 0 0 1 8 0v4 M12 15v3',
  ban: 'M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z M4.93 4.93l14.14 14.14',
}

function groupForRoute(routeName) {
  return menuGroups.find((group) => group.items.some((item) => item.name === routeName))?.key || ''
}

function toggleMenu(key) {
  openMenuKey.value = openMenuKey.value === key ? '' : key
}

watch(
  () => route.name,
  (routeName) => {
    const activeGroup = groupForRoute(routeName)
    if (activeGroup) openMenuKey.value = activeGroup
  },
  { immediate: true },
)

async function handleLogout() {
  try {
    await adminLogout()
  } finally {
    authStore.clearSession()
    router.push('/login')
  }
}

function openUserFrontend() {
  window.location.assign(userFrontendUrl)
}

function resolveHttpUrl(value) {
  try {
    const url = new URL(value, window.location.origin)
    return ['http:', 'https:'].includes(url.protocol) ? url.href : window.location.origin
  } catch {
    return window.location.origin
  }
}
</script>

<template>
  <main class="admin-page">
    <aside class="admin-sidebar">
      <div class="admin-brand">
        <strong>TheOnly</strong>
        <span>管理后台</span>
      </div>

      <nav class="admin-menu">
        <RouterLink
          class="admin-menu-link"
          :class="{ active: route.name === 'admin.dashboard' }"
          :to="{ name: 'admin.dashboard' }"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path :d="iconPaths.dashboard" />
          </svg>
          <span>仪表盘</span>
        </RouterLink>

        <div
          v-for="group in menuGroups"
          :key="group.key"
          class="admin-menu-group"
          :class="{ 'has-active-item': groupForRoute(route.name) === group.key }"
        >
          <button
            class="admin-menu-title"
            type="button"
            :aria-expanded="openMenuKey === group.key"
            @click="toggleMenu(group.key)"
          >
            <span>{{ group.title }}</span>
            <span class="admin-menu-arrow" :class="{ open: openMenuKey === group.key }">⌄</span>
          </button>
          <Transition name="admin-submenu">
            <div v-show="openMenuKey === group.key" class="admin-submenu">
              <RouterLink
                v-for="item in group.items"
                :key="item.name"
                class="admin-submenu-link"
                :class="{ active: route.name === item.name }"
                :to="{ name: item.name }"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path :d="iconPaths[item.icon]" />
                </svg>
                <span>{{ item.label }}</span>
              </RouterLink>
            </div>
          </Transition>
        </div>
      </nav>

      <div class="admin-sidebar-footer">
        <RouterLink
          class="admin-sidebar-user"
          :class="{ active: route.name === 'admin.accountSecurity' }"
          :to="{ name: 'admin.accountSecurity' }"
          title="账号安全"
        >
          <div class="admin-avatar-circle">{{ (authStore.user?.displayName || authStore.user?.nickname || 'A').charAt(0).toUpperCase() }}</div>
          <div class="admin-user-meta">
            <strong>{{ authStore.user?.displayName || authStore.user?.nickname || '管理员' }}</strong>
            <span>账号安全 · 修改密码</span>
          </div>
          <svg class="admin-account-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path :d="iconPaths.lock" />
          </svg>
        </RouterLink>
      </div>
    </aside>

    <section class="admin-content">
      <header class="admin-topbar">
        <div>
          <p class="eyebrow">Admin Console</p>
          <h1>{{ route.meta.title || '管理后台' }}</h1>
        </div>
        <div class="admin-actions">
          <el-button @click="openUserFrontend">用户端</el-button>
          <el-button type="primary" @click="handleLogout">退出</el-button>
        </div>
      </header>

      <RouterView />
    </section>
  </main>
</template>
