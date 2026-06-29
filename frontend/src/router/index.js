import { createRouter, createWebHistory } from 'vue-router'
import { fetchCurrentUser } from '../api/auth'
import { useAuthStore } from '../stores/auth'

const LoginPage = () => import('../views/LoginPage.vue')
const InvitePage = () => import('../views/InvitePage.vue')
const LegalPage = () => import('../views/LegalPage.vue')
const ContactPage = () => import('../views/ContactPage.vue')
const PaymentPage = () => import('../views/PaymentPage.vue')
const PaymentResultPage = () => import('../views/PaymentResultPage.vue')
const SettingsPage = () => import('../views/SettingsPage.vue')
const SubscribePage = () => import('../views/SubscribePage.vue')
const UsagePage = () => import('../views/UsagePage.vue')
const AboutPage = () => import('../views/AboutPage.vue')
const UserShell = () => import('../views/UserShell.vue')
const NotFoundPage = () => import('../views/NotFoundPage.vue')

const routes = [
  {
    path: '/',
    name: 'home',
    component: UserShell,
    meta: { title: '首页' },
  },
  {
    path: '/agents',
    name: 'agents',
    component: UserShell,
    meta: { title: '角色' },
  },
  {
    path: '/me',
    name: 'me',
    component: UserShell,
    meta: { title: '我的' },
  },
  {
    path: '/login',
    name: 'login',
    component: LoginPage,
    meta: { title: '登录' },
  },
  {
    path: '/privacy',
    name: 'privacy',
    component: LegalPage,
    meta: { title: '隐私政策' },
  },
  {
    path: '/terms',
    name: 'terms',
    component: LegalPage,
    meta: { title: '服务协议' },
  },
  {
    path: '/subscribe',
    name: 'subscribe',
    component: SubscribePage,
    meta: { requiresAuth: true, title: '订阅' },
  },
  {
    path: '/payment',
    name: 'payment',
    component: PaymentPage,
    meta: { requiresAuth: true, title: '支付' },
  },
  {
    path: '/payment/result',
    name: 'paymentResult',
    component: PaymentResultPage,
    meta: { requiresAuth: true, title: '支付结果' },
  },
  {
    path: '/invite',
    name: 'invite',
    component: InvitePage,
    meta: { requiresAuth: true, title: '邀请好友' },
  },
  {
    path: '/security',
    name: 'security',
    component: LegalPage,
    meta: { title: '安全合规' },
  },
  {
    path: '/faq',
    name: 'faq',
    component: LegalPage,
    meta: { title: '常见问题' },
  },
  {
    path: '/notice',
    name: 'notice',
    component: LegalPage,
    meta: { title: '用户须知' },
  },
  {
    path: '/contact',
    name: 'contact',
    component: ContactPage,
    meta: { title: '联系我们' },
  },
  {
    path: '/settings',
    name: 'settings',
    component: SettingsPage,
    meta: { title: '设置' },
  },
  {
    path: '/about',
    name: 'about',
    component: AboutPage,
    meta: { title: '关于' },
  },
  {
    path: '/usage',
    name: 'usage',
    component: UsagePage,
    meta: { requiresAuth: true, title: '使用记录' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: NotFoundPage,
    meta: { title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

let sessionValidated = sessionStorage.getItem('yunxi_session_validated') === '1'

router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  if (!sessionValidated) {
    try {
      const response = await fetchCurrentUser({ silent: true })
      authStore.setSession(null, response.data)
    } catch {
      authStore.clearSession()
    } finally {
      sessionValidated = true
      sessionStorage.setItem('yunxi_session_validated', '1')
    }
  }
  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && authStore.isAuthenticated) {
    return { name: 'home' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - TheOnly` : 'TheOnly'
})

export default router
