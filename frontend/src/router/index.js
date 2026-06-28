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

const routes = [
  {
    path: '/',
    name: 'home',
    component: UserShell,
  },
  {
    path: '/agents',
    name: 'agents',
    component: UserShell,
  },
  {
    path: '/me',
    name: 'me',
    component: UserShell,
  },
  {
    path: '/login',
    name: 'login',
    component: LoginPage,
  },
  {
    path: '/privacy',
    name: 'privacy',
    component: LegalPage,
  },
  {
    path: '/terms',
    name: 'terms',
    component: LegalPage,
  },
  {
    path: '/subscribe',
    name: 'subscribe',
    component: SubscribePage,
    meta: { requiresAuth: true },
  },
  {
    path: '/payment',
    name: 'payment',
    component: PaymentPage,
    meta: { requiresAuth: true },
  },
  {
    path: '/payment/result',
    name: 'paymentResult',
    component: PaymentResultPage,
    meta: { requiresAuth: true },
  },
  {
    path: '/invite',
    name: 'invite',
    component: InvitePage,
    meta: { requiresAuth: true },
  },
  {
    path: '/security',
    name: 'security',
    component: LegalPage,
  },
  {
    path: '/faq',
    name: 'faq',
    component: LegalPage,
  },
  {
    path: '/notice',
    name: 'notice',
    component: LegalPage,
  },
  {
    path: '/contact',
    name: 'contact',
    component: ContactPage,
  },
  {
    path: '/settings',
    name: 'settings',
    component: SettingsPage,
  },
  {
    path: '/about',
    name: 'about',
    component: AboutPage,
  },
  {
    path: '/usage',
    name: 'usage',
    component: UsagePage,
    meta: { requiresAuth: true },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

let sessionValidated = false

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

export default router
