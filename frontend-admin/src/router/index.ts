import { createRouter, createWebHistory } from 'vue-router';
import { useAdminAuthStore } from '@/stores/auth';

export const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        { path: '', redirect: '/dashboard' },
        { path: 'dashboard', component: () => import('@/views/DashboardView.vue') },
        { path: 'users', component: () => import('@/views/UsersView.vue') },
        { path: 'members', component: () => import('@/views/MembersView.vue') },
        { path: 'agents', component: () => import('@/views/AgentsView.vue') },
        { path: 'models', component: () => import('@/views/ModelsView.vue') },
        { path: 'tools', component: () => import('@/views/ToolsView.vue') },
        { path: 'generations', component: () => import('@/views/GenerationsView.vue') },
        { path: 'announcements', component: () => import('@/views/AnnouncementsView.vue') },
        { path: 'article-channels', component: () => import('@/views/ArticleChannelsView.vue') },
        { path: 'tutorials', component: () => import('@/views/TutorialsView.vue') },
        { path: 'mail-center', component: () => import('@/views/MailCenterView.vue') },
        { path: 'sms-settings', component: () => import('@/views/SmsSettingsView.vue') },
        { path: 'payment-online', component: () => import('@/views/PaymentOnlineView.vue') },
        { path: 'payment-orders', component: () => import('@/views/PaymentOrdersView.vue') },
        { path: 'payment-refunds', component: () => import('@/views/PaymentRefundsView.vue') },
        { path: 'payment-withdrawals', component: () => import('@/views/PaymentWithdrawalsView.vue') },
        { path: 'payment-report', component: () => import('@/views/PaymentReportView.vue') },
        { path: 'content-settings', component: () => import('@/views/ContentSettingsView.vue') },
        { path: 'feedbacks', component: () => import('@/views/FeedbacksView.vue') },
        { path: 'account', component: () => import('@/views/AccountView.vue') }
      ]
    }
  ]
});

router.beforeEach((to) => {
  const authStore = useAdminAuthStore();
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return '/login';
  }
  if (to.path === '/login' && authStore.isLoggedIn) {
    return '/dashboard';
  }
});
