<template>
  <el-container class="admin-shell">
    <el-aside width="220px" class="admin-aside">
      <div class="brand">
        <strong>云羲AI</strong>
        <span>管理后台</span>
      </div>
      <el-menu router :default-active="route.path" background-color="#111827" text-color="#cbd5e1" active-text-color="#ffffff">
        <el-menu-item index="/dashboard">仪表盘</el-menu-item>
        <el-sub-menu index="/system">
          <template #title>系统管理</template>
          <el-menu-item index="/models">模型管理</el-menu-item>
          <el-menu-item index="/tools">工具管理</el-menu-item>
          <el-menu-item index="/article-channels">文章频道</el-menu-item>
          <el-menu-item index="/tutorials">教程管理</el-menu-item>
          <el-menu-item index="/content-settings">内容配置</el-menu-item>
          <el-menu-item index="/mail-center">邮件管理</el-menu-item>
          <el-menu-item index="/sms-settings">短信管理</el-menu-item>
          <el-menu-item index="/announcements">公告管理</el-menu-item>
          <el-menu-item index="/account">账号设置</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="/operation">
          <template #title>用户运营</template>
          <el-menu-item index="/users">用户管理</el-menu-item>
          <el-menu-item index="/members">会员管理</el-menu-item>
          <el-menu-item index="/agents">代理管理</el-menu-item>
          <el-menu-item index="/feedbacks">意见反馈</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="/payment">
          <template #title>支付管理</template>
          <el-menu-item index="/payment-online">支付设置</el-menu-item>
          <el-menu-item index="/payment-orders">订单管理</el-menu-item>
          <el-menu-item index="/payment-refunds">退款管理</el-menu-item>
          <el-menu-item index="/payment-withdrawals">提现管理</el-menu-item>
          <el-menu-item index="/payment-report">订单报表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="/records">
          <template #title>业务记录</template>
          <el-menu-item index="/generations">生成记录</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container class="admin-content-shell">
      <el-header class="admin-header">
        <div>
          <h1>{{ pageTitle }}</h1>
          <p>Vue 3 + Spring Boot 前后端分离管理台</p>
        </div>
        <el-dropdown>
          <el-button>
            {{ authStore.username }}
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="admin-main">
        <RouterView />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAdminAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAdminAuthStore();

const titles: Record<string, string> = {
  '/dashboard': '仪表盘',
  '/users': '用户管理',
  '/members': '会员管理',
  '/agents': '代理管理',
  '/models': '模型管理',
  '/tools': '工具管理',
  '/generations': '生成记录',
  '/announcements': '公告管理',
  '/article-channels': '文章频道',
  '/tutorials': '教程管理',
  '/mail-center': '邮件管理',
  '/sms-settings': '短信管理',
  '/payment-online': '支付设置',
  '/payment-orders': '订单管理',
  '/payment-refunds': '退款管理',
  '/payment-withdrawals': '提现管理',
  '/payment-report': '订单报表',
  '/content-settings': '内容配置',
  '/feedbacks': '意见反馈',
  '/account': '账号设置'
};

const pageTitle = computed(() => titles[route.path] || '管理后台');

function logout() {
  authStore.clearSession();
  router.replace('/login');
}
</script>

