import { createRouter, createWebHistory } from 'vue-router';
import { h } from 'vue';
import { useAuthStore } from '@/stores/auth';

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/home' },
    { path: '/home', component: () => import('@/views/HomeView.vue'), meta: { public: true, showTabbar: true } },
    { path: '/article-library', component: () => import('@/views/ArticleLibraryView.vue'), meta: { public: true } },
    { path: '/templates', component: () => import('@/views/TemplateView.vue'), meta: { public: true, showTabbar: true } },
    { path: '/generate/:toolCode', component: () => import('@/views/GenerateView.vue'), meta: { requiresAuth: true } },
    { path: '/history', component: () => import('@/views/HistoryView.vue'), meta: { requiresAuth: true, showTabbar: true } },
    { path: '/history/:id', component: () => import('@/views/HistoryDetailView.vue'), meta: { requiresAuth: true } },
    { path: '/profile', component: () => import('@/views/ProfileView.vue'), meta: { public: true, showTabbar: true } },
    { path: '/settings', component: () => import('@/views/SettingsView.vue'), meta: { public: true } },
    { path: '/customer-service', component: () => import('@/views/CustomerServiceView.vue'), meta: { public: true } },
    { path: '/feedback', component: () => import('@/views/FeedbackView.vue'), meta: { public: true } },
    { path: '/member', component: () => import('@/views/MemberView.vue'), meta: { public: true } },
    { path: '/agent', component: () => import('@/views/AgentView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/invite', component: () => import('@/views/AgentInviteView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/income', component: () => import('@/views/AgentIncomeView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/customers', component: () => import('@/views/AgentFansView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/fans', redirect: '/agent/customers' },
    { path: '/agent/reward-orders', component: () => import('@/views/AgentRewardOrdersView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/withdraw', component: () => import('@/views/AgentWithdrawView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/withdraw-orders', component: () => import('@/views/AgentWithdrawalOrdersView.vue'), meta: { requiresAuth: true } },
    { path: '/agent/pay', component: () => import('@/views/MemberView.vue'), meta: { requiresAuth: true } },
    { path: '/login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
    { path: '/register', component: () => import('@/views/RegisterView.vue'), meta: { public: true } },
    { path: '/forgot-password', component: () => import('@/views/ForgotPasswordView.vue'), meta: { public: true } },
    { path: '/tutorial', component: () => import('@/views/TutorialView.vue'), meta: { public: true } },
    { path: '/tutorial/:id', component: () => import('@/views/TutorialDetailView.vue'), meta: { public: true } },
    { path: '/privacy', component: () => import('@/views/PrivacyView.vue'), meta: { public: true } },
    { path: '/terms', component: () => import('@/views/TermsView.vue'), meta: { public: true } },
    { path: '/payment-agreement', component: () => import('@/views/PaymentAgreementView.vue'), meta: { public: true } },
    {
      // 安全修复：捕获未匹配路由，避免空白页
      path: '/:pathMatch(.*)*',
      component: {
        render: () => h('div', { style: 'min-height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;padding:24px' }, [
          h('h1', { style: 'font-size:48px;margin:0' }, '404'),
          h('p', { style: 'color:#666;margin:0' }, '页面不存在'),
          h('a', { href: '/home', style: 'color:#4a7dff' }, '返回首页')
        ])
      },
      meta: { public: true }
    }
  ]
});

router.beforeEach((to) => {
  const authStore = useAuthStore();
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return {
      path: '/login',
      query: { redirect: to.fullPath }
    };
  }
});
