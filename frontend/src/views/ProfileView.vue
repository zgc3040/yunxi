<template>
  <MobileLayout>
    <template v-if="isAgentProfile">
      <section class="agent-profile">
        <div class="agent-visual" @click="goLoginIfNeeded">
          <button class="avatar agent-avatar" :class="{ 'has-avatar': !!displayUser?.avatarUrl }" type="button" :disabled="uploadingAvatar" @click.stop="chooseAvatar">
            <img v-if="displayUser?.avatarUrl" :src="displayUser.avatarUrl" alt="头像" />
            <span v-else aria-hidden="true"></span>
            <input ref="avatarInput" type="file" accept="image/*" @change="submitAvatar" />
          </button>
          <div>
            <h1>{{ displayUser?.nickname || displayUser?.username || '代理中心' }}</h1>
            <p>{{ agentLevelText }}</p>
          </div>
        </div>

        <section class="agent-vip-card">
          <span class="agent-member-icon">
            <img v-if="memberPromoIcon" :src="memberPromoIcon" alt="" @error="memberPromoIcon = ''" />
          </span>
          <div>
            <strong>{{ agentMemberTitle }}</strong>
            <small>{{ vipMemberExpireText }}</small>
          </div>
          <button v-if="showAgentMemberOpenButton" class="agent-member-open" type="button" @click="openMember">开通</button>
        </section>

        <section class="agent-income-card">
          <div class="agent-income-head">
            <div>
              <span>可提现收入(元)</span>
              <strong>{{ formatAmount(agentCenter?.withdrawableIncome) }}</strong>
            </div>
            <button type="button" @click="openWithdraw">去提现</button>
          </div>
          <div class="agent-stats">
            <button type="button" @click="openAgentCustomers">
              <span>累计客户(人)</span>
              <strong>{{ agentCenter?.totalCustomers || 0 }}</strong>
            </button>
            <button type="button" @click="openWithdrawOrders">
              <span>累计提现(元)</span>
              <strong>{{ formatAmount(agentCenter?.totalWithdraw) }}</strong>
            </button>
            <button type="button" @click="openAgentIncome">
              <span>累计收入(元)</span>
              <strong>{{ formatAmount(agentCenter?.totalIncome) }}</strong>
            </button>
          </div>
        </section>

        <section class="agent-action-panel">
          <button v-for="item in agentActions" :key="item.code" type="button" @click="handleAgentAction(item)">
            <span class="agent-action-icon">
              <img v-if="agentActionIcon(item.code)" :src="agentActionIcon(item.code)" alt="" @error="clearAgentActionIcon(item.code)" />
            </span>
            <strong>{{ item.name }}</strong>
          </button>
        </section>

        <section class="menu-panel agent-menu-panel">
          <button v-for="menu in menus" :key="menu.code" type="button" @click="handleMenu(menu)">
            <span class="menu-icon" :class="[{ 'has-image': !!menu.icon }, `menu-code-${menu.code}`]">
              <img v-if="menu.icon" class="auto-theme-image" :src="menu.icon" alt="" @error="menu.icon = ''" />
            </span>
            <strong>{{ menu.name }}</strong>
          </button>
        </section>
      </section>
    </template>

    <template v-else>
    <section class="profile-hero" @click="goLoginIfNeeded">
      <button class="avatar" :class="{ 'has-avatar': !!displayUser?.avatarUrl }" type="button" :disabled="uploadingAvatar" @click.stop="chooseAvatar">
        <img v-if="displayUser?.avatarUrl" :src="displayUser.avatarUrl" alt="头像" />
        <span v-else aria-hidden="true"></span>
        <input ref="avatarInput" type="file" accept="image/*" @change="submitAvatar" />
      </button>
      <div>
        <h1>{{ displayUser ? displayUser.username : '未登录' }}</h1>
        <p>{{ profileLine }}</p>
        <small v-if="avatarMessage" class="avatar-message">{{ avatarMessage }}</small>
      </div>
    </section>

    <section class="promo-card member-card">
      <span class="promo-icon">
        <img v-if="memberPromoIcon" :src="memberPromoIcon" alt="" @error="memberPromoIcon = ''" />
      </span>
      <div>
        <strong>{{ displayUser?.isMember === 1 ? '会员已开通' : '充值会员' }}</strong>
        <small>{{ memberLine }}</small>
      </div>
      <button type="button" @click.stop="openMember">{{ displayUser?.isMember === 1 ? '续费' : '去开通' }}</button>
    </section>

    <section class="promo-card agent-card" @click="openAgent">
      <span class="promo-icon">
        <img v-if="agentPromoIcon" :src="agentPromoIcon" alt="" @error="agentPromoIcon = ''" />
      </span>
      <div>
        <strong>加入代理</strong>
        <small>让每一次分享都变成收入</small>
      </div>
      <button type="button" @click.stop="openAgent">查看</button>
    </section>

    <section class="menu-panel">
      <button v-for="menu in menus" :key="menu.code" type="button" @click="handleMenu(menu)">
        <span class="menu-icon" :class="[{ 'has-image': !!menu.icon }, `menu-code-${menu.code}`]">
          <img v-if="menu.icon" class="auto-theme-image" :src="menu.icon" alt="" @error="menu.icon = ''" />
        </span>
        <strong>{{ menu.name }}</strong>
      </button>
    </section>

    <button v-if="authStore.isLoggedIn" class="logout-button" type="button" @click="logout">
      退出登录
    </button>
    </template>

    <div v-if="showAlipayNotice" class="profile-dialog-mask" role="dialog" aria-modal="true" @click.self="showAlipayNotice = false">
      <section class="profile-dialog">
        <h2>请先绑定收款账户</h2>
        <p>请先在个人设置里绑定支付宝收款账户，绑定成功后即可申请提现。</p>
        <div class="profile-dialog-actions">
          <button type="button" @click="showAlipayNotice = false">取消</button>
          <button type="button" @click="goBindAlipay">去绑定</button>
        </div>
      </section>
    </div>
  </MobileLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MobileLayout from '@/layouts/MobileLayout.vue';
import { getUserCenter, updateAvatar, type AgentCenter, type ProfileMenu } from '@/api/user';
import { getUiIconConfig, type UiIconConfig } from '@/api/system';
import { useAppCacheStore } from '@/stores/appCache';
import { useAuthStore, type AuthUserState } from '@/stores/auth';

const router = useRouter();
const authStore = useAuthStore();
const appCache = useAppCacheStore();
const menus = ref<ProfileMenu[]>(fallbackMenus());
const centerUser = ref<AuthUserState | null>(null);
const agentCenter = ref<AgentCenter | null>(null);
const DEFAULT_MEMBER_PROMO_ICON = '/icons/member-promo.png';
const DEFAULT_AGENT_PROMO_ICON = '/icons/agent-promo.png';
const DEFAULT_AGENT_ACTION_ICONS: Record<string, string> = {
  REWARD_ORDER: '/icons/agent-reward-order.png',
  INCOME_DETAIL: '/icons/agent-income.png',
  FANS: '/icons/agent-customers.png',
  INVITE_POSTER: '/icons/agent-invite.png'
};
const memberPromoIcon = ref(DEFAULT_MEMBER_PROMO_ICON);
const agentPromoIcon = ref(DEFAULT_AGENT_PROMO_ICON);
const agentActionIcons = ref<Record<string, string>>({ ...DEFAULT_AGENT_ACTION_ICONS });
const avatarInput = ref<HTMLInputElement | null>(null);
const uploadingAvatar = ref(false);
const avatarMessage = ref('');
const showAlipayNotice = ref(false);
const agentActions = [
  { code: 'REWARD_ORDER', name: '奖励订单' },
  { code: 'INCOME_DETAIL', name: '收入明细' },
  { code: 'FANS', name: '我的客户' },
  { code: 'INVITE_POSTER', name: '邀请海报' }
];

const displayUser = computed(() => centerUser.value || authStore.user);
const isAgentProfile = computed(() => authStore.isLoggedIn && agentCenter.value?.active === 1);
const agentLevelText = computed(() => agentCenter.value?.level || '代理会员');
const showAgentMemberOpenButton = computed(() => isAgentProfile.value && displayUser.value?.isMember !== 1);
const agentMemberTitle = computed(() => showAgentMemberOpenButton.value ? 'VIP会员已过期' : '您已成为VIP会员');
const vipMemberExpireText = computed(() => {
  if (showAgentMemberOpenButton.value) {
    return '开通会员后可继续使用会员权益';
  }
  return displayUser.value?.memberExpireTime ? `有效期至 ${displayUser.value.memberExpireTime}` : '永久';
});
const profileLine = computed(() => {
  if (!displayUser.value) {
    return '点击登录后使用 AI 工具';
  }
  if (displayUser.value.isMember === 1) {
    const level = displayUser.value.memberLevel || '会员';
    return level.includes('会员') ? level : `${level}会员`;
  }
  return `免费试用剩余 ${displayUser.value.remainGenerateCount} 次`;
});
const memberLine = computed(() => {
  if (!displayUser.value || displayUser.value.isMember !== 1) {
    return '玩转改写，乐趣翻倍';
  }
  return displayUser.value.memberExpireTime ? `有效期至 ${displayUser.value.memberExpireTime}` : '长期有效';
});

onMounted(() => {
  appCache.hydrate();
  applyCachedProfile();
  loadCenter();
  loadPromoIcons();
});

async function loadPromoIcons() {
  try {
    const result = await getUiIconConfig();
    memberPromoIcon.value = result.data.memberPromoIcon || DEFAULT_MEMBER_PROMO_ICON;
    agentPromoIcon.value = result.data.agentPromoIcon || DEFAULT_AGENT_PROMO_ICON;
    agentActionIcons.value = resolveAgentActionIcons(result.data);
    appCache.set('ui-icons', result.data);
  } catch {
    if (!memberPromoIcon.value) {
      memberPromoIcon.value = DEFAULT_MEMBER_PROMO_ICON;
    }
    if (!agentPromoIcon.value) {
      agentPromoIcon.value = DEFAULT_AGENT_PROMO_ICON;
    }
    agentActionIcons.value = { ...DEFAULT_AGENT_ACTION_ICONS };
  }
}

async function loadCenter() {
  try {
    const result = await getUserCenter();
    menus.value = mergeDefaultMenuIcons(result.data.menus);
    if (result.data.user) {
      centerUser.value = result.data.user;
      authStore.setUser(result.data.user);
    }
    agentCenter.value = result.data.agent || null;
    if (authStore.user?.id) {
      appCache.set(`user-center:${authStore.user.id}`, result.data);
    }
  } catch {
    if (!menus.value.length) {
      menus.value = fallbackMenus();
    }
  }
}

function applyCachedProfile() {
  const cachedIcons = appCache.get<UiIconConfig>('ui-icons');
  if (cachedIcons) {
    memberPromoIcon.value = cachedIcons.memberPromoIcon || DEFAULT_MEMBER_PROMO_ICON;
    agentPromoIcon.value = cachedIcons.agentPromoIcon || DEFAULT_AGENT_PROMO_ICON;
    agentActionIcons.value = resolveAgentActionIcons(cachedIcons);
  }
  const userId = authStore.user?.id;
  const cachedCenter = userId ? appCache.get<{ user?: AuthUserState; menus: ProfileMenu[]; agent?: AgentCenter }>(`user-center:${userId}`) : null;
  if (cachedCenter) {
    menus.value = mergeDefaultMenuIcons(cachedCenter.menus);
    centerUser.value = cachedCenter.user || null;
    agentCenter.value = cachedCenter.agent || null;
  }
}

function goLoginIfNeeded() {
  if (!authStore.isLoggedIn) {
    router.push('/login');
  }
}

function chooseAvatar() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/profile' } });
    return;
  }
  avatarMessage.value = '';
  avatarInput.value?.click();
}

async function submitAvatar(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) {
    return;
  }
  if (!file.type.startsWith('image/')) {
    avatarMessage.value = '请选择图片文件';
    input.value = '';
    return;
  }
  if (file.size > 5 * 1024 * 1024) {
    avatarMessage.value = '头像不能超过5MB';
    input.value = '';
    return;
  }
  uploadingAvatar.value = true;
  avatarMessage.value = '头像上传中';
  try {
    const result = await updateAvatar(file);
    centerUser.value = result.data;
    authStore.setUser(result.data);
    avatarMessage.value = '头像已更新';
  } catch (error: any) {
    avatarMessage.value = error?.message || '头像上传失败';
  } finally {
    uploadingAvatar.value = false;
    input.value = '';
  }
}

function openMember() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/member' } });
    return;
  }
  router.push('/member');
}

function openAgent() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/agent' } });
    return;
  }
  router.push('/agent');
}

function handleMenu(menu: ProfileMenu) {
  if (menu.code === 'SETTINGS') {
    router.push('/settings');
    return;
  }
  if (menu.actionType === 'ROUTE' && menu.actionValue) {
    router.push(menu.actionValue);
    return;
  }
  if (menu.actionType === 'LINK' && menu.actionValue) {
    window.location.href = menu.actionValue;
    return;
  }
  window.alert('客服功能后续接入');
}

function handleAgentAction(item: { code?: string; name: string }) {
  if (item.code === 'REWARD_ORDER') {
    router.push('/agent/reward-orders');
    return;
  }
  if (item.code === 'INVITE_POSTER') {
    router.push('/agent/invite');
    return;
  }
  if (item.code === 'INCOME_DETAIL') {
    router.push('/agent/income');
    return;
  }
  if (item.code === 'FANS') {
    router.push('/agent/customers');
    return;
  }
  openAgentPlaceholder(`${item.name}功能后续接入`);
}

function openAgentCustomers() {
  router.push('/agent/customers');
}

function openAgentIncome() {
  router.push('/agent/income');
}

function openWithdrawOrders() {
  router.push('/agent/withdraw-orders');
}

function resolveAgentActionIcons(config: UiIconConfig) {
  return {
    REWARD_ORDER: config.agentRewardOrderIcon || DEFAULT_AGENT_ACTION_ICONS.REWARD_ORDER,
    INCOME_DETAIL: config.agentIncomeIcon || DEFAULT_AGENT_ACTION_ICONS.INCOME_DETAIL,
    FANS: config.agentCustomersIcon || DEFAULT_AGENT_ACTION_ICONS.FANS,
    INVITE_POSTER: config.agentInviteIcon || DEFAULT_AGENT_ACTION_ICONS.INVITE_POSTER
  };
}

function agentActionIcon(code?: string) {
  return code ? agentActionIcons.value[code] || '' : '';
}

function clearAgentActionIcon(code?: string) {
  if (!code) {
    return;
  }
  agentActionIcons.value = {
    ...agentActionIcons.value,
    [code]: ''
  };
}

function openWithdraw() {
  if (!displayUser.value?.alipayAccount) {
    showAlipayNotice.value = true;
    return;
  }
  router.push('/agent/withdraw');
}

function goBindAlipay() {
  showAlipayNotice.value = false;
  router.push('/settings');
}

function openAgentPlaceholder(message: string) {
  window.alert(message);
}

function formatAmount(value?: number | string) {
  const amount = Number(value || 0);
  if (!Number.isFinite(amount)) {
    return '0';
  }
  return amount % 1 === 0 ? String(amount) : amount.toFixed(2).replace(/0+$/, '').replace(/\.$/, '');
}

function logout() {
  authStore.clearToken();
  centerUser.value = null;
  agentCenter.value = null;
}

function fallbackMenus(): ProfileMenu[] {
  return [
    { code: 'CUSTOMER_SERVICE', name: '联系客服', icon: '/icons/customer-service.svg', actionType: 'ROUTE', actionValue: '/customer-service' },
    { code: 'SETTINGS', name: '个人设置', icon: '/icons/settings.svg', actionType: 'ROUTE', actionValue: '/settings' },
    { code: 'FEEDBACK', name: '意见反馈', icon: '/icons/feedback.svg', actionType: 'ROUTE', actionValue: '/feedback' }
  ];
}

function mergeDefaultMenuIcons(remoteMenus: ProfileMenu[]) {
  const iconByCode = Object.fromEntries(fallbackMenus().map((menu) => [menu.code, menu.icon || '']));
  return remoteMenus.map((menu) => ({
    ...menu,
    icon: menu.icon || iconByCode[menu.code] || ''
  }));
}
</script>

<style scoped>
.profile-hero {
  display: flex;
  min-height: clamp(176px, 52vw, 220px);
  align-items: center;
  gap: clamp(16px, 5vw, 24px);
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) 0;
  padding: clamp(34px, 10vw, 46px) clamp(20px, 7vw, 34px) clamp(54px, 16vw, 70px);
  background:
    linear-gradient(135deg, rgba(75, 139, 255, 0.94), rgba(38, 185, 166, 0.72)),
    var(--app-primary);
}

.agent-profile {
  min-height: calc(100vh - 74px);
  margin: calc(-1 * clamp(14px, 4vw, 18px)) calc(-1 * clamp(12px, 4vw, 16px)) 0;
  padding-bottom: clamp(18px, 5vw, 26px);
  background:
    linear-gradient(
      180deg,
      color-mix(in srgb, var(--app-success) 8%, var(--app-bg)) 0%,
      var(--app-bg) 58%
    );
  color: var(--app-text);
}

.agent-visual {
  display: flex;
  min-height: clamp(174px, 46vw, 220px);
  align-items: flex-start;
  gap: clamp(12px, 4vw, 18px);
  padding: clamp(24px, 7vw, 34px) clamp(18px, 5vw, 26px) clamp(58px, 16vw, 76px);
  background:
    radial-gradient(circle at 18% 22%, rgba(42, 197, 180, 0.32), transparent 28%),
    linear-gradient(135deg, #4b68d8 0%, #2d8ac4 48%, #31b79d 100%);
  color: #fff;
}

.agent-visual h1 {
  margin: 4px 0 8px;
  font-size: clamp(20px, 5.8vw, 26px);
  font-weight: 600;
}

.agent-visual p {
  margin: 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: clamp(12px, 3.4vw, 14px);
}

.agent-avatar {
  width: clamp(50px, 14vw, 62px);
  height: clamp(50px, 14vw, 62px);
  border-width: 3px;
}

.agent-vip-card,
.agent-income-card,
.agent-action-panel,
.agent-menu-panel {
  margin-right: clamp(14px, 4vw, 18px);
  margin-left: clamp(14px, 4vw, 18px);
}

.agent-vip-card {
  display: grid;
  min-height: clamp(82px, 23vw, 98px);
  grid-template-columns: clamp(54px, 15vw, 64px) minmax(0, 1fr) auto;
  align-items: center;
  gap: clamp(10px, 3vw, 14px);
  margin-top: calc(-1 * clamp(42px, 12vw, 56px));
  border-radius: 8px;
  padding: clamp(16px, 4.6vw, 20px);
  background: linear-gradient(105deg, #ffe9b8 0%, #fff4d7 100%);
  box-shadow: 0 12px 28px rgba(129, 104, 60, 0.18);
}

.agent-member-icon {
  display: grid;
  width: clamp(38px, 11vw, 48px);
  height: clamp(38px, 11vw, 48px);
  place-items: center;
}

.agent-member-icon img {
  width: clamp(36px, 10.5vw, 46px);
  height: clamp(36px, 10.5vw, 46px);
  object-fit: contain;
}

.agent-vip-card strong,
.agent-vip-card small {
  display: block;
}

.agent-vip-card strong {
  color: #6b4a17;
  font-size: clamp(17px, 4.8vw, 20px);
  font-weight: 600;
}

.agent-vip-card small {
  margin-top: 8px;
  color: #8a681f;
  font-size: clamp(13px, 3.7vw, 15px);
}

.agent-member-open {
  display: grid;
  min-width: clamp(58px, 16vw, 70px);
  height: clamp(32px, 9vw, 38px);
  place-items: center;
  border: 0;
  border-radius: 999px;
  padding: 0 clamp(12px, 3.8vw, 16px);
  background: #1687f5;
  color: #fff;
  font-size: clamp(13px, 3.6vw, 15px);
  line-height: 1;
  white-space: nowrap;
}

.agent-income-card {
  margin-top: clamp(14px, 4vw, 18px);
  border-radius: 8px;
  padding: clamp(18px, 5vw, 24px);
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.agent-income-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.agent-income-head span,
.agent-stats span {
  display: block;
  color: var(--app-text-subtle);
  font-size: clamp(13px, 3.7vw, 15px);
}

.agent-income-head strong {
  display: block;
  margin-top: 16px;
  color: var(--app-text);
  font-size: clamp(24px, 7vw, 32px);
  font-weight: 600;
}

.agent-income-head button {
  height: clamp(34px, 9.6vw, 40px);
  flex: 0 0 auto;
  border: 0;
  border-radius: 999px;
  padding: 0 clamp(14px, 4vw, 18px);
  background: var(--app-primary);
  color: #fff;
  font-size: clamp(13px, 3.6vw, 15px);
}

.agent-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: clamp(8px, 3vw, 12px);
  margin-top: clamp(26px, 7vw, 34px);
  text-align: center;
}

.agent-stats button {
  min-width: 0;
  border: 0;
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: center;
}

.agent-stats button + button {
  border-left: 1px solid var(--app-border);
}

.agent-stats strong {
  display: block;
  margin-top: 10px;
  color: var(--app-text);
  font-size: clamp(20px, 5.8vw, 27px);
  font-weight: 500;
}

.agent-action-panel {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(8px, 2.5vw, 12px);
  margin-top: clamp(14px, 4vw, 18px);
  border-radius: 8px;
  padding: clamp(18px, 5vw, 24px) clamp(8px, 2.6vw, 12px);
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.agent-action-panel button {
  display: grid;
  min-height: clamp(68px, 20vw, 82px);
  grid-template-rows: clamp(40px, 11.5vw, 46px) auto;
  justify-items: center;
  align-items: center;
  gap: 8px;
  border: 0;
  background: transparent;
  color: var(--app-text);
}

.agent-action-icon {
  display: grid;
  width: clamp(40px, 11.5vw, 46px);
  height: clamp(40px, 11.5vw, 46px);
  place-items: center;
}

.agent-action-icon img {
  display: block;
  width: clamp(38px, 10.8vw, 44px);
  height: clamp(38px, 10.8vw, 44px);
  object-fit: contain;
}

.agent-action-panel strong {
  display: block;
  line-height: 1.2;
  font-size: clamp(12px, 3.5vw, 14px);
  font-weight: 500;
}

.agent-menu-panel {
  margin-top: clamp(10px, 3.4vw, 14px);
}

.avatar {
  display: grid;
  position: relative;
  width: clamp(72px, 22vw, 88px);
  height: clamp(72px, 22vw, 88px);
  place-items: center;
  overflow: hidden;
  flex: 0 0 auto;
  border: 4px solid rgba(255, 255, 255, 0.56);
  border-radius: 50%;
  background: #747474;
  color: #e5e5e5;
  font-size: 30px;
  font-weight: 700;
  cursor: pointer;
  padding: 0;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar.has-avatar {
  background: transparent;
}

.avatar input {
  display: none;
}

.avatar span {
  position: relative;
  width: 54px;
  height: 54px;
}

.avatar span::before {
  position: absolute;
  top: 1px;
  left: 16px;
  width: 22px;
  height: 24px;
  border-radius: 50%;
  background: #c7c7c7;
  content: "";
}

.avatar span::after {
  position: absolute;
  right: 2px;
  bottom: 0;
  left: 2px;
  height: 28px;
  border-radius: 28px 28px 12px 12px;
  background: #c7c7c7;
  content: "";
}

.avatar-message {
  display: block;
  margin-top: 8px;
  color: rgba(255, 255, 255, 0.84);
  font-size: 12px;
}

.profile-hero h1 {
  margin: 0 0 10px;
  color: #fff;
  font-size: clamp(22px, 6.8vw, 28px);
  font-weight: 500;
}

.profile-hero p {
  margin: 0;
  color: rgba(255, 255, 255, 0.76);
  font-size: clamp(13px, 3.8vw, 15px);
}

.promo-card {
  display: grid;
  min-height: clamp(82px, 25vw, 94px);
  grid-template-columns: clamp(48px, 14vw, 58px) minmax(0, 1fr) auto;
  align-items: center;
  gap: clamp(10px, 3.6vw, 16px);
  border-radius: 8px;
  padding: clamp(14px, 4.5vw, 18px);
}

.member-card {
  margin-top: -36px;
  background: linear-gradient(105deg, #fff6d6, #d9f5ff);
  box-shadow: var(--app-shadow);
}

.agent-card {
  margin-top: 12px;
  background: linear-gradient(105deg, #fff0e6, #eef4ff);
  box-shadow: var(--app-shadow);
}

.promo-icon {
  display: grid;
  width: clamp(44px, 13vw, 52px);
  height: clamp(44px, 13vw, 52px);
  place-items: center;
}

.promo-icon img {
  width: clamp(38px, 11vw, 44px);
  height: clamp(38px, 11vw, 44px);
  object-fit: contain;
}

.promo-card strong,
.promo-card small {
  display: block;
}

.promo-card strong {
  color: #14233a;
  font-size: clamp(16px, 4.6vw, 18px);
  font-weight: 600;
}

.promo-card small {
  margin-top: 7px;
  color: #66748a;
  font-size: clamp(12px, 3.6vw, 14px);
}

.promo-card button {
  display: grid;
  width: clamp(76px, 20vw, 88px);
  height: clamp(34px, 10vw, 38px);
  place-items: center;
  border: 0;
  border-radius: 19px;
  padding: 0;
  background: var(--app-primary);
  color: #fff;
  line-height: 1;
  text-align: center;
  white-space: nowrap;
}

.agent-card {
  cursor: pointer;
}

.menu-panel {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: clamp(6px, 2.4vw, 10px);
  margin-top: clamp(14px, 4.6vw, 20px);
  border-radius: 8px;
  padding: clamp(10px, 3.2vw, 14px) clamp(6px, 2.4vw, 10px);
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
}

.menu-panel button {
  display: grid;
  min-height: clamp(62px, 18vw, 76px);
  place-items: center;
  gap: 4px;
  border: 0;
  background: transparent;
  color: var(--app-text);
}

.menu-icon {
  display: grid;
  width: clamp(38px, 11vw, 48px);
  height: clamp(38px, 11vw, 48px);
  place-items: center;
  border-radius: 0;
  background: transparent;
}

.menu-icon.has-image {
  width: clamp(38px, 11vw, 48px);
  height: clamp(38px, 11vw, 48px);
}

.menu-icon img {
  display: block;
  width: clamp(24px, 7.2vw, 30px);
  height: clamp(24px, 7.2vw, 30px);
  object-fit: contain;
}

.menu-code-FEEDBACK img {
  transform: none;
}

.auto-theme-image {
  filter: brightness(0);
}

@media (prefers-color-scheme: dark) {
  .auto-theme-image {
    filter: brightness(0) invert(1);
  }
}

.menu-panel strong {
  font-size: clamp(13px, 3.8vw, 15px);
  font-weight: 500;
}

.logout-button {
  width: 100%;
  height: 48px;
  margin-top: 24px;
  border: 0;
  border-radius: 24px;
  background: color-mix(in srgb, var(--app-danger) 12%, var(--app-surface));
  color: var(--app-danger);
  font-size: 16px;
}

.profile-dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: grid;
  place-items: center;
  padding: 24px;
  background: color-mix(in srgb, #000 42%, transparent);
}

.profile-dialog {
  display: grid;
  width: min(100%, 320px);
  gap: 14px;
  border-radius: 8px;
  padding: 22px 20px 18px;
  background: var(--app-surface);
  box-shadow: var(--app-shadow);
  text-align: center;
}

.profile-dialog h2,
.profile-dialog p {
  margin: 0;
}

.profile-dialog h2 {
  color: var(--app-text);
  font-size: 19px;
  font-weight: 600;
}

.profile-dialog p {
  color: var(--app-text-muted);
  font-size: 14px;
  line-height: 1.7;
}

.profile-dialog-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 4px;
}

.profile-dialog-actions button {
  height: 42px;
  border-radius: 8px;
  font-size: 15px;
}

.profile-dialog-actions button:first-child {
  border: 1px solid var(--app-border);
  background: var(--app-surface);
  color: var(--app-text-muted);
}

.profile-dialog-actions button:last-child {
  border: 0;
  background: var(--app-primary);
  color: #fff;
}
</style>
