import { createRouter, createWebHistory } from 'vue-router'
import { useAdminAuthStore } from '../stores/adminAuth'
import { fetchCurrentAdmin } from '../api/adminAuth'

const AdminLogin = () => import('../views/AdminLogin.vue')
const AdminLayout = () => import('../views/AdminLayout.vue')
const AdminHome = () => import('../views/admin/AdminHome.vue')
const AccountSecurityPage = () => import('../views/admin/AccountSecurityPage.vue')
const ActiveMessageConfigPage = () => import('../views/admin/ActiveMessageConfigPage.vue')
const AnnouncementsPage = () => import('../views/admin/AnnouncementsPage.vue')
const ChatMonitorPage = () => import('../views/admin/ChatMonitorPage.vue')
const ContentAuditPage = () => import('../views/admin/ContentAuditPage.vue')
const ContentConfigPage = () => import('../views/admin/ContentConfigPage.vue')
const HomeCardsPage = () => import('../views/admin/HomeCardsPage.vue')
const ErrorLogsPage = () => import('../views/admin/ErrorLogsPage.vue')
const MailConfigPage = () => import('../views/admin/MailConfigPage.vue')
const ModelManagementPage = () => import('../views/admin/ModelManagementPage.vue')
const OrdersPage = () => import('../views/admin/OrdersPage.vue')
const PlansPage = () => import('../views/admin/PlansPage.vue')
const PaymentSettingsPage = () => import('../views/admin/PaymentSettingsPage.vue')
const QuotaAdjustLogsPage = () => import('../views/admin/QuotaAdjustLogsPage.vue')
const QuotaDeductLogsPage = () => import('../views/admin/QuotaDeductLogsPage.vue')
const RolesPage = () => import('../views/admin/RolesPage.vue')
const SmsConfigPage = () => import('../views/admin/SmsConfigPage.vue')
const StickersPage = () => import('../views/admin/StickersPage.vue')
const IpBansPage = () => import('../views/admin/IpBansPage.vue')
const UsersPage = () => import('../views/admin/UsersPage.vue')

const routes = [
  {
    path: '/',
    redirect: '/dashboard',
  },
  {
    path: '/login',
    name: 'login',
    component: AdminLogin,
  },
  {
    path: '/',
    component: AdminLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'admin.dashboard',
        component: AdminHome,
        meta: { title: '仪表盘', requiresAuth: true },
      },
      {
        path: 'account-security',
        name: 'admin.accountSecurity',
        component: AccountSecurityPage,
        meta: { title: '账号安全', requiresAuth: true },
      },
      {
        path: 'roles',
        name: 'admin.roles',
        component: RolesPage,
        meta: { title: '角色管理', requiresAuth: true },
      },
      {
        path: 'models',
        name: 'admin.models',
        component: ModelManagementPage,
        meta: { title: '模型管理', requiresAuth: true },
      },
      {
        path: 'content-config',
        name: 'admin.contentConfig',
        component: ContentConfigPage,
        meta: { title: '内容配置', requiresAuth: true },
      },
      {
        path: 'home-cards',
        name: 'admin.homeCards',
        component: HomeCardsPage,
        meta: { title: '首页卡片', requiresAuth: true },
      },
      {
        path: 'content-audit',
        name: 'admin.contentAudit',
        component: ContentAuditPage,
        meta: { title: '内容审核', requiresAuth: true },
      },
      {
        path: 'mail-config',
        name: 'admin.mailConfig',
        component: MailConfigPage,
        meta: { title: '邮件配置', requiresAuth: true },
      },
      {
        path: 'sms-config',
        name: 'admin.smsConfig',
        component: SmsConfigPage,
        meta: { title: '短信配置', requiresAuth: true },
      },
      {
        path: 'active-message-config',
        name: 'admin.activeMessageConfig',
        component: ActiveMessageConfigPage,
        meta: { title: '主动消息配置', requiresAuth: true },
      },
      {
        path: 'stickers',
        name: 'admin.stickers',
        component: StickersPage,
        meta: { title: '表情包管理', requiresAuth: true },
      },
      {
        path: 'announcements',
        name: 'admin.announcements',
        component: AnnouncementsPage,
        meta: { title: '公告管理', requiresAuth: true },
      },
      {
        path: 'ip-bans',
        name: 'admin.ipBans',
        component: IpBansPage,
        meta: { title: 'IP 封禁管理', requiresAuth: true },
      },
      {
        path: 'user-management',
        name: 'admin.userManagement',
        component: UsersPage,
        meta: { title: '用户管理', requiresAuth: true },
      },
      {
        path: 'plans',
        name: 'admin.plans',
        component: PlansPage,
        meta: { title: '套餐管理', requiresAuth: true },
      },
      {
        path: 'payment-settings',
        name: 'admin.paymentSettings',
        component: PaymentSettingsPage,
        meta: { title: '支付设置', requiresAuth: true },
      },
      {
        path: 'chat-monitor',
        name: 'admin.chatMonitor',
        component: ChatMonitorPage,
        meta: { title: '实时监控', requiresAuth: true },
      },
      {
        path: 'orders',
        name: 'admin.orders',
        component: OrdersPage,
        meta: { title: '订单管理', requiresAuth: true },
      },
      {
        path: 'logs/quota-adjustments',
        name: 'admin.quotaAdjustLogs',
        component: QuotaAdjustLogsPage,
        meta: { title: '额度调整日志', requiresAuth: true },
      },
      {
        path: 'logs/quota-deductions',
        name: 'admin.quotaDeductLogs',
        component: QuotaDeductLogsPage,
        meta: { title: '额度扣减日志', requiresAuth: true },
      },
      {
        path: 'logs/errors',
        name: 'admin.errorLogs',
        component: ErrorLogsPage,
        meta: { title: '错误日志', requiresAuth: true },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

let sessionValidated = false

router.beforeEach(async (to) => {
  const authStore = useAdminAuthStore()
  if (!sessionValidated) {
    try {
      const response = await fetchCurrentAdmin({ silent: true })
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
    return { name: 'admin.dashboard' }
  }
  return true
})

export default router
