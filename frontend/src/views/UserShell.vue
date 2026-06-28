<script setup>
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchCurrentUser, logout } from '../api/auth'
import { useAuthStore } from '../stores/auth'
import { resolveUserAvatarUrl } from '../utils/userAvatar'
import { useWechatBind } from '../composables/useWechatBind'
import { useQuotaRefresh } from '../composables/useQuotaRefresh'
import { useAnnouncementRefresh } from '../composables/useAnnouncementRefresh'
import { useRoleWorkspace } from '../composables/useRoleWorkspace'
import AnnouncementDialog from './user/AnnouncementDialog.vue'
import HomeLanding from './user/HomeLanding.vue'
import UserMePage from './user/UserMePage.vue'
import RoleDetailDialog from './user/RoleDetailDialog.vue'
import WechatBindDialog from './user/WechatBindDialog.vue'
import CustomRoleDialog from './user/CustomRoleDialog.vue'

const authStore = useAuthStore()
const route = useRoute()
const router = useRouter()

const isLoggedIn = computed(() => authStore.isAuthenticated)
const activeTab = computed(() => route.name || 'home')
const userAvatarUrl = computed(() => resolveUserAvatarUrl(authStore.user))
const userDisplayName = computed(() => resolveUserDisplayName(authStore.user))
const userMembershipStatus = computed(() => authStore.user?.membershipStatus || '非会员')

const navItems = [
  { name: 'home', label: '首页', mark: '⌂' },
  { name: 'agents', label: '角色', mark: '◇' },
  { name: 'me', label: '我的', mark: '○' },
]

// ─── Wechat Bind (composable) ────────────────────────────────────────
const {
  bindDialogVisible, bindInfo, bindStatus, bindQrImageUrl, bindingRole,
  creatingBind, bindCountdown, bindStatusText, isBindSuccess, isBindExpired,
  startBind, refreshBindQrCode, stopBindPolling,
} = useWechatBind({
  isLoggedIn,
  goLogin: () => router.push({ name: 'login', query: { redirect: route.fullPath || '/' } }),
  onBound: async () => {
    ElMessage.success('微信激活成功')
    await loadQuota()
    await loadRoles()
  },
})

// ─── Quota & Announcement (composables) ──────────────────────────────
const userId = computed(() => authStore.user?.id || authStore.user?.phone)
const { quota, quotaPercent, loadQuota, startRefresh: startQuotaRefresh, stopRefresh: stopQuotaRefresh } = useQuotaRefresh({ isLoggedIn, activeTab })
const { visibleAnnouncement, loadAnnouncement, startRefresh: startAnnouncementRefresh, stopRefresh: stopAnnouncementRefresh, closeAnnouncement } = useAnnouncementRefresh({ isLoggedIn, userId })

const {
  roles, selectedRole, loadingRoles, detailVisible, customDialogVisible, savingCustomRole,
  editingCustomRoleId, roleCategory, customRoleForm, platformRoles, myRoles, roleProfile,
  editMode, savingRoleEdit,
  loadRoles, openRole, openEditRole, saveRoleEdit, cancelRoleEdit,
  handleBindFromDetail, openCreateCustomRole,
  saveCustomRole, removeCustomRole,
} = useRoleWorkspace({ isLoggedIn, goLogin, onBind: startBind })

// ─── Data Loading ────────────────────────────────────────────────────
async function loadCurrentUser() {
  if (!authStore.isAuthenticated) { authStore.clearSession(); return }
  try {
    const response = await fetchCurrentUser()
    authStore.setSession(null, response.data)
    await loadQuota()
    await loadRoles()
    await loadAnnouncement()
  } catch {
    authStore.clearSession()
  }
}

async function handleLogout() {
  try {
    await logout()
  } finally {
    authStore.clearSession()
    quota.value = null
    selectedRole.value = null
    visibleAnnouncement.value = null
    stopQuotaRefresh()
    stopAnnouncementRefresh()
  }
}

function goLogin() {
  router.push({ name: 'login', query: { redirect: route.fullPath || '/' } })
}

function openAgentWorkspace() {
  router.push({ name: 'agents' })
}

function switchTab(name) {
  router.push({ name })
}

function handleMeShortcut(type) {
  if (!isLoggedIn.value) { goLogin(); return }
  if (type === 'usage') { router.push({ name: 'usage' }); return }
  if (type === 'subscribe') { router.push({ name: 'subscribe' }); return }
  if (type === 'invite') { router.push({ name: 'invite' }); return }
  if (type === 'settings') { router.push({ name: 'settings' }); return }
  ElMessage.info('功能正在接入中')
}

function resolveUserDisplayName(user) {
  if (user?.displayName) return user.displayName
  if (user?.phone && user.phone.length >= 4) return `用户${user.phone.slice(-4)}`
  return user?.nickname || '用户'
}

onMounted(async () => {
  if (authStore.isAuthenticated) {
    await loadCurrentUser()
  } else {
    await loadRoles()
  }
  startQuotaRefresh()
  startAnnouncementRefresh()
})

watch([activeTab, isLoggedIn], () => {
  startQuotaRefresh()
  startAnnouncementRefresh()
})
</script>

<template>
  <main class="app-page user-page mobile-shell">
    <HomeLanding v-if="activeTab === 'home'" @open-agents="openAgentWorkspace" />

    <section v-if="activeTab === 'agents'" id="agent-workspace" class="agent-page">
      <section class="role-section agent-gallery">
        <div class="section-title">
          <div>
            <p class="eyebrow">Agents</p>
            <h2>角色模板</h2>
            <p class="section-desc">可以先浏览模板；创建、绑定和互动需要登录。</p>
          </div>
        </div>
        <div class="role-grid">
          <article class="agent-template-card create-agent-card" @click="openCreateCustomRole">
            <div>
              <h3>自定义角色</h3>
              <p>从名字、人设、背景、规则和记忆开始，创建你的专属 AI 陪伴。</p>
            </div>
            <button class="create-role-action" type="button" @click.stop="openCreateCustomRole">
              <strong>创建角色</strong>
            </button>
          </article>

          <div class="role-category-switch" aria-label="角色分类">
            <button type="button" :class="{ active: roleCategory === 'platform' }" @click="roleCategory = 'platform'">
              平台角色
            </button>
            <button type="button" :class="{ active: roleCategory === 'mine' }" @click="roleCategory = 'mine'">
              我的角色
            </button>
          </div>

          <template v-if="roleCategory === 'mine'">
            <article v-for="role in myRoles" :key="role.roleKey" class="agent-template-card custom-card">
              <header>
                <div class="role-card-copy">
                  <div class="role-title-row">
                    <h3>{{ role.name }}</h3>
                    <div class="role-badges">
                      <span>我的角色</span>
                    </div>
                  </div>
                  <p>{{ role.description || '我的专属角色' }}</p>
                </div>
              </header>
              <div class="tag-row role-tag-row">
                <span v-for="tag in role.tags" :key="tag">{{ tag }}</span>
              </div>
              <div class="card-actions">
                <button class="role-action primary" type="button" @click="openRole(role)">查看</button>
                <button
                  v-if="role.bindStatus === 'ACTIVE'"
                  class="role-action wechat"
                  type="button"
                  disabled
                >已激活</button>
                <button
                  v-else
                  class="role-action wechat"
                  type="button"
                  @click="startBind(role)"
                >{{ role.bindStatus === 'INACTIVE' ? '待激活' : '绑定微信' }}</button>
                <button class="role-action edit" type="button" @click="openEditRole(role)">编辑</button>
                <button class="role-action danger" type="button" @click="removeCustomRole(role)">删除</button>
              </div>
            </article>
            <div v-if="!myRoles.length && !loadingRoles" class="role-empty-card">
              <strong>还没有我的角色</strong>
              <p>可以先创建一个自定义角色，保存后会显示在这里。</p>
            </div>
          </template>

          <template v-else>
            <article v-for="role in platformRoles" :key="role.roleKey" class="agent-template-card">
              <header>
                <div class="role-card-copy">
                  <div class="role-title-row">
                    <h3>{{ role.name }}</h3>
                    <div class="role-badges"><span>平台角色</span></div>
                  </div>
                  <p>{{ role.description || '平台角色模板' }}</p>
                </div>
              </header>
              <div class="tag-row role-tag-row">
                <span v-for="tag in role.tags" :key="tag">{{ tag }}</span>
              </div>
              <div class="card-actions card-actions-3col">
                <button class="role-action primary" type="button" @click="openRole(role)">查看详情</button>
                <button class="role-action edit" type="button" @click="openEditRole(role)">编辑</button>
                <button
                  v-if="role.bindStatus === 'ACTIVE'"
                  class="role-action wechat"
                  type="button"
                  disabled
                >已激活</button>
                <button
                  v-else
                  class="role-action wechat"
                  type="button"
                  @click="startBind(role)"
                >{{ role.bindStatus === 'INACTIVE' ? '待激活' : '绑定微信' }}</button>
              </div>
            </article>
            <div v-if="!platformRoles.length && !loadingRoles" class="role-empty-card">
              <strong>暂无平台角色</strong>
              <p>后台添加并启用平台角色后，会自动显示在这里。</p>
            </div>
          </template>
        </div>
      </section>
      <nav class="home-footer-links">
        <RouterLink to="/security">安全与合规性说明</RouterLink>
        <RouterLink to="/faq">常见问题</RouterLink>
        <RouterLink to="/contact">联系我们</RouterLink>
      </nav>
    </section>

    <UserMePage
      v-if="activeTab === 'me'"
      :auth-store="authStore"
      :is-logged-in="isLoggedIn"
      :quota="quota"
      :quota-percent="quotaPercent"
      :user-avatar-url="userAvatarUrl"
      :user-display-name="userDisplayName"
      :user-membership-status="userMembershipStatus"
      @login="goLogin"
      @shortcut="handleMeShortcut"
      @logout="handleLogout"
    />

    <nav class="bottom-nav" aria-label="底部导航">
      <button
        v-for="item in navItems"
        :key="item.name"
        :class="{ active: activeTab === item.name }"
        @click="switchTab(item.name)"
      >
        <span>{{ item.mark }}</span>
        <strong>{{ item.label }}</strong>
      </button>
    </nav>

    <AnnouncementDialog
      v-if="visibleAnnouncement"
      :announcement="visibleAnnouncement"
      @close="closeAnnouncement"
    />

    <RoleDetailDialog
      v-model:visible="detailVisible"
      :role="selectedRole"
      :is-logged-in="isLoggedIn"
      :creating-bind="creatingBind"
      :role-profile="roleProfile"
      :bind-status="selectedRole?.bindStatus"
      :edit-mode="editMode"
      :saving="savingRoleEdit"
      @bind="handleBindFromDetail"
      @save="saveRoleEdit"
      @cancel="cancelRoleEdit"
    />

    <WechatBindDialog
      v-model:visible="bindDialogVisible"
      :bind-info="bindInfo"
      :bind-qr-image-url="bindQrImageUrl"
      :binding-role="bindingRole"
      :creating-bind="creatingBind"
      :bind-countdown="bindCountdown"
      :bind-status-text="bindStatusText"
      :is-bind-success="isBindSuccess"
      :is-bind-expired="isBindExpired"
      @refresh="refreshBindQrCode"
      @close="stopBindPolling"
    />

    <CustomRoleDialog
      v-model:visible="customDialogVisible"
      :editing-role-id="editingCustomRoleId"
      :form="customRoleForm"
      :saving="savingCustomRole"
      @save="saveCustomRole"
    />
  </main>
</template>
