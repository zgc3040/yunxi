<template>
  <div class="settings-grid">
    <div class="settings-nav">
      <el-button
        v-for="item in sectionItems"
        :key="item.key"
        :type="activeSection === item.key ? 'primary' : 'default'"
        plain
        @click="scrollToSection(item.key)"
      >
        {{ item.label }}
      </el-button>
    </div>

    <el-card ref="contentSection">
      <template #header>协议内容</template>
      <el-tabs v-model="activeCode" @tab-change="loadContent">
        <el-tab-pane label="服务协议" name="TERMS" />
        <el-tab-pane label="隐私政策" name="PRIVACY" />
        <el-tab-pane label="代理开通须知" name="AGENT_NOTICE" />
        <el-tab-pane label="支付协议" name="PAYMENT_AGREEMENT" />
        <el-tab-pane label="提现规则" name="WITHDRAWAL_RULES" />
        <el-tab-pane label="奖励说明" name="REWARD_RULES" />
        <el-tab-pane label="生成结果提示" name="GENERATE_RESULT_HINT" />
      </el-tabs>
      <el-form label-width="86px" class="content-form">
        <el-form-item label="标题">
          <el-input v-model="contentForm.title" />
        </el-form-item>
        <el-form-item label="正文">
          <el-input
            v-model="contentForm.content"
            type="textarea"
            :rows="14"
            :disabled="uploadingContentImage"
            placeholder="可输入文字，也可以直接粘贴图片"
            @paste="handleContentPaste"
          />
          <div v-if="uploadingContentImage" class="paste-upload-tip">图片上传中...</div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingContent" @click="saveContent">保存内容</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card ref="serviceSection">
      <template #header>联系客服配置</template>
      <el-form label-width="100px">
        <el-form-item label="二维码图片">
          <div class="image-upload-row">
            <el-upload
              action="#"
              accept="image/*"
              :show-file-list="false"
              :http-request="uploadServiceQr"
            >
              <el-button type="primary" plain>添加图片</el-button>
            </el-upload>
            <el-button v-if="serviceForm.qrUrl" link type="danger" @click="serviceForm.qrUrl = ''">清空</el-button>
          </div>
        </el-form-item>
        <el-form-item label="服务时间">
          <el-input v-model="serviceForm.serviceTime" />
        </el-form-item>
        <el-form-item label="提示文案">
          <el-input v-model="serviceForm.tip" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingService" @click="saveService">保存客服配置</el-button>
        </el-form-item>
      </el-form>
      <div v-if="serviceForm.qrUrl" class="qr-preview">
        <img :src="serviceForm.qrUrl" alt="客服二维码预览" />
      </div>
    </el-card>

    <el-card ref="iconsSection">
      <template #header>界面图标配置</template>
      <el-alert
        class="mail-tip"
        type="info"
        :closable="false"
        show-icon
        title="点击添加图片上传后会同步到用户端；留空则不显示自定义图片。"
      />
      <el-form class="icon-config-form" label-position="top">
        <div class="home-card-switches">
          <span class="switch-group-title">首页核心入口显示</span>
          <el-switch v-model="iconForm.homeArticleCardEnabled" active-text="文章库" />
          <el-switch v-model="iconForm.homeLinkCardEnabled" active-text="链接改写" />
          <el-switch v-model="iconForm.homeCopyCardEnabled" active-text="文案改写" />
        </div>
        <div class="icon-field-grid">
          <div v-for="item in iconFieldItems" :key="item.key" class="icon-config-row">
            <span class="icon-config-label">{{ item.label }}</span>
            <div class="image-upload-row icon-config-actions">
              <el-upload
                action="#"
                accept="image/*"
                :show-file-list="false"
                :http-request="(options: UploadOptions) => uploadUiIcon(options, item.key)"
              >
                <el-button type="primary" plain>添加图片</el-button>
              </el-upload>
              <img
                v-if="iconForm[item.key]"
                class="inline-icon-preview"
                :class="{ 'banner-preview': isWideImageField(item.key) }"
                :src="iconForm[item.key]"
                alt=""
              />
              <el-button v-if="iconForm[item.key]" link type="danger" @click="iconForm[item.key] = ''">清空</el-button>
            </div>
          </div>
        </div>
        <el-form-item>
          <el-button type="primary" :loading="savingIcons" @click="saveIcons">保存图标配置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import {
  getAdminContent,
  getCustomerServiceConfig,
  getUiIconConfig,
  uploadImage,
  updateAdminContent,
  updateCustomerServiceConfig,
  updateUiIconConfig
} from '@/api/admin';

type ContentCode = 'TERMS' | 'PRIVACY' | 'AGENT_NOTICE' | 'PAYMENT_AGREEMENT' | 'WITHDRAWAL_RULES' | 'REWARD_RULES' | 'GENERATE_RESULT_HINT';

const activeCode = ref<ContentCode>('TERMS');
const savingContent = ref(false);
const savingService = ref(false);
const savingIcons = ref(false);
const uploadingContentImage = ref(false);
const contentForm = reactive({ title: '', content: '' });
const serviceForm = reactive({ qrUrl: '', serviceTime: '', tip: '' });
const iconForm = reactive({
  customerServiceIcon: '',
  settingsIcon: '',
  feedbackIcon: '',
  loginLogoUrl: '',
  passwordLoginEnabled: true,
  mobileLoginEnabled: true,
  wechatLoginEnabled: true,
  wechatLoginIcon: '',
  accountLoginIcon: '',
  mobileLoginIcon: '',
  tabHomeIcon: '',
  tabTemplateIcon: '',
  tabHistoryIcon: '',
  tabProfileIcon: '',
  generateLoadingIcon: '',
  wechatPayIcon: '',
  alipayIcon: '',
  copyIcon: '',
  memberPromoIcon: '',
  agentPromoIcon: '',
  agentRewardOrderIcon: '',
  agentIncomeIcon: '',
  agentCustomersIcon: '',
  agentInviteIcon: '',
  homeHeroImage: '',
  homeArticleCardEnabled: true,
  homeLinkCardEnabled: true,
  homeCopyCardEnabled: true,
  homeArticleCardImage: '',
  homeLinkCardImage: '',
  homeCopyCardImage: ''
});
const iconFieldItems = [
  { key: 'homeHeroImage', label: '首页顶部图' },
  { key: 'homeArticleCardImage', label: '文章库卡片背景' },
  { key: 'homeLinkCardImage', label: '链接改写卡片背景' },
  { key: 'homeCopyCardImage', label: '文案改写卡片背景' },
  { key: 'customerServiceIcon', label: '联系客服图标' },
  { key: 'settingsIcon', label: '个人设置图标' },
  { key: 'feedbackIcon', label: '意见反馈图标' },
  { key: 'loginLogoUrl', label: '登录中心图标' },
  { key: 'wechatLoginIcon', label: '微信登录图标' },
  { key: 'accountLoginIcon', label: '账号登录图标' },
  { key: 'mobileLoginIcon', label: '手机登录图标' },
  { key: 'tabHomeIcon', label: '首页图标' },
  { key: 'tabTemplateIcon', label: '模板图标' },
  { key: 'tabHistoryIcon', label: '历史图标' },
  { key: 'tabProfileIcon', label: '我的图标' },
  { key: 'generateLoadingIcon', label: '生成加载图标' },
  { key: 'wechatPayIcon', label: '微信支付图标' },
  { key: 'alipayIcon', label: '支付宝图标' },
  { key: 'copyIcon', label: '复制图标' },
  { key: 'memberPromoIcon', label: '会员图标' },
  { key: 'agentPromoIcon', label: '代理图标' },
  { key: 'agentRewardOrderIcon', label: '奖励订单图标' },
  { key: 'agentIncomeIcon', label: '收入明细图标' },
  { key: 'agentCustomersIcon', label: '我的客户图标' },
  { key: 'agentInviteIcon', label: '邀请海报图标' }
] as const;
type IconFieldKey = (typeof iconFieldItems)[number]['key'];
type UploadOptions = { file: File };
type SectionKey = 'content' | 'service' | 'icons';
const defaultIconValues: Partial<Record<IconFieldKey, string>> = {
  wechatPayIcon: '/icons/wechat-pay.png',
  alipayIcon: '/icons/alipay.png',
  memberPromoIcon: '/icons/member-promo.png',
  agentPromoIcon: '/icons/agent-promo.png',
  agentRewardOrderIcon: '/icons/agent-reward-order.png',
  agentIncomeIcon: '/icons/agent-income.png',
  agentCustomersIcon: '/icons/agent-customers.png',
  agentInviteIcon: '/icons/agent-invite.png',
  accountLoginIcon: '/icons/account-login.png',
  mobileLoginIcon: '/icons/mobile-login.png'
};
const activeSection = ref<SectionKey>('content');
const contentSection = ref();
const serviceSection = ref();
const iconsSection = ref();
const sectionItems: { key: SectionKey; label: string }[] = [
  { key: 'content', label: '协议内容' },
  { key: 'service', label: '联系客服配置' },
  { key: 'icons', label: '界面图标配置' }
];
const sectionRefs: Record<SectionKey, typeof contentSection> = {
  content: contentSection,
  service: serviceSection,
  icons: iconsSection
};

onMounted(async () => {
  await Promise.all([loadContent(), loadService(), loadIcons()]);
});

async function loadContent() {
  try {
    const result = await getAdminContent(activeCode.value);
    contentForm.title = result.data.title;
    contentForm.content = result.data.content;
  } catch {
    const fallback = defaultContent(activeCode.value);
    contentForm.title = fallback.title;
    contentForm.content = fallback.content;
  }
}

async function saveContent() {
  savingContent.value = true;
  try {
    await updateAdminContent(activeCode.value, contentForm);
    ElMessage.success('内容已保存');
  } finally {
    savingContent.value = false;
  }
}

async function handleContentPaste(event: ClipboardEvent) {
  const items = Array.from(event.clipboardData?.items || []);
  const imageItem = items.find((item) => item.kind === 'file' && item.type.startsWith('image/'));
  const imageFile = imageItem?.getAsFile();
  if (!imageFile) {
    return;
  }
  event.preventDefault();
  uploadingContentImage.value = true;
  try {
    const result = await uploadImage(imageFile);
    insertContentAtCursor(event.target as HTMLTextAreaElement | null, `\n![图片](${result.data.url})\n`);
    ElMessage.success('图片已插入');
  } finally {
    uploadingContentImage.value = false;
  }
}

function insertContentAtCursor(target: HTMLTextAreaElement | null, value: string) {
  const content = contentForm.content || '';
  if (!target || typeof target.selectionStart !== 'number') {
    contentForm.content = `${content}${value}`;
    return;
  }
  const start = target.selectionStart;
  const end = target.selectionEnd;
  contentForm.content = `${content.slice(0, start)}${value}${content.slice(end)}`;
  requestAnimationFrame(() => {
    const position = start + value.length;
    target.focus();
    target.setSelectionRange(position, position);
  });
}

function defaultContent(code: ContentCode) {
  if (code === 'REWARD_RULES') {
    return {
      title: '奖励说明',
      content: '1、奖励订单仅展示平台发放的奖励，包括后台手动奖励和系统自动奖励。\n2、客户开通会员产生的分成收入，请在收入明细中查看。\n3、奖励金额计入可提现收入，提现规则以平台页面展示为准。'
    };
  }
  const titleMap: Record<ContentCode, string> = {
    TERMS: '服务协议',
    PRIVACY: '隐私政策',
    AGENT_NOTICE: '代理开通须知',
    PAYMENT_AGREEMENT: '支付协议',
    WITHDRAWAL_RULES: '提现规则',
    REWARD_RULES: '奖励说明',
    GENERATE_RESULT_HINT: '生成结果提示'
  };
  return { title: titleMap[code], content: '' };
}

async function loadService() {
  const result = await getCustomerServiceConfig();
  serviceForm.qrUrl = result.data.qrUrl || '';
  serviceForm.serviceTime = result.data.serviceTime || '';
  serviceForm.tip = result.data.tip || '';
}

async function saveService() {
  savingService.value = true;
  try {
    await updateCustomerServiceConfig(serviceForm);
    ElMessage.success('客服配置已保存');
  } finally {
    savingService.value = false;
  }
}

async function loadIcons() {
  const result = await getUiIconConfig();
  iconForm.customerServiceIcon = result.data.customerServiceIcon || '';
  iconForm.settingsIcon = result.data.settingsIcon || '';
  iconForm.feedbackIcon = result.data.feedbackIcon || '';
  iconForm.loginLogoUrl = result.data.loginLogoUrl || '';
  iconForm.passwordLoginEnabled = result.data.passwordLoginEnabled !== false;
  iconForm.mobileLoginEnabled = result.data.mobileLoginEnabled !== false;
  iconForm.wechatLoginEnabled = result.data.wechatLoginEnabled !== false;
  iconForm.wechatLoginIcon = result.data.wechatLoginIcon || '';
  iconForm.accountLoginIcon = result.data.accountLoginIcon || defaultIconValues.accountLoginIcon || '';
  iconForm.mobileLoginIcon = result.data.mobileLoginIcon || defaultIconValues.mobileLoginIcon || '';
  iconForm.tabHomeIcon = result.data.tabHomeIcon || '';
  iconForm.tabTemplateIcon = result.data.tabTemplateIcon || '';
  iconForm.tabHistoryIcon = result.data.tabHistoryIcon || '';
  iconForm.tabProfileIcon = result.data.tabProfileIcon || '';
  iconForm.generateLoadingIcon = result.data.generateLoadingIcon || '';
  iconForm.wechatPayIcon = result.data.wechatPayIcon || defaultIconValues.wechatPayIcon || '';
  iconForm.alipayIcon = result.data.alipayIcon || defaultIconValues.alipayIcon || '';
  iconForm.copyIcon = result.data.copyIcon || '';
  iconForm.memberPromoIcon = result.data.memberPromoIcon || defaultIconValues.memberPromoIcon || '';
  iconForm.agentPromoIcon = result.data.agentPromoIcon || defaultIconValues.agentPromoIcon || '';
  iconForm.agentRewardOrderIcon = result.data.agentRewardOrderIcon || defaultIconValues.agentRewardOrderIcon || '';
  iconForm.agentIncomeIcon = result.data.agentIncomeIcon || defaultIconValues.agentIncomeIcon || '';
  iconForm.agentCustomersIcon = result.data.agentCustomersIcon || defaultIconValues.agentCustomersIcon || '';
  iconForm.agentInviteIcon = result.data.agentInviteIcon || defaultIconValues.agentInviteIcon || '';
  iconForm.homeHeroImage = result.data.homeHeroImage || '';
  iconForm.homeArticleCardEnabled = result.data.homeArticleCardEnabled !== false;
  iconForm.homeLinkCardEnabled = result.data.homeLinkCardEnabled !== false;
  iconForm.homeCopyCardEnabled = result.data.homeCopyCardEnabled !== false;
  iconForm.homeArticleCardImage = result.data.homeArticleCardImage || '';
  iconForm.homeLinkCardImage = result.data.homeLinkCardImage || '';
  iconForm.homeCopyCardImage = result.data.homeCopyCardImage || '';
}

async function saveIcons() {
  savingIcons.value = true;
  try {
    await updateUiIconConfig(iconForm);
    ElMessage.success('图标配置已保存');
  } finally {
    savingIcons.value = false;
  }
}

async function uploadImageField(options: UploadOptions, target: Record<string, string | boolean>, key: string) {
  const result = await uploadImage(options.file);
  target[key] = result.data.url;
  ElMessage.success('图片已上传');
}

function uploadServiceQr(options: UploadOptions) {
  return uploadImageField(options, serviceForm, 'qrUrl');
}

function uploadUiIcon(options: UploadOptions, key: IconFieldKey) {
  return uploadImageField(options, iconForm, key);
}

function isWideImageField(key: IconFieldKey) {
  return key === 'homeHeroImage'
    || key === 'homeArticleCardImage'
    || key === 'homeLinkCardImage'
    || key === 'homeCopyCardImage';
}

function scrollToSection(key: SectionKey) {
  activeSection.value = key;
  const component = sectionRefs[key].value;
  const element = component?.$el as HTMLElement | undefined;
  element?.scrollIntoView({ behavior: 'smooth', block: 'start' });
}
</script>

<style scoped>
.settings-grid {
  display: grid;
  gap: 18px;
}

.settings-nav {
  position: sticky;
  top: -20px;
  z-index: 20;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: -20px -20px 0;
  padding: 14px 20px;
  border-bottom: 1px solid #e5e7eb;
  border-radius: 0;
  background: #ffffff;
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.06);
}

:deep(.el-card) {
  scroll-margin-top: 76px;
}

.content-form {
  margin-top: 12px;
}

.paste-upload-tip {
  margin-top: 8px;
  color: #409eff;
  font-size: 13px;
}

.home-card-switches {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px 24px;
  margin-bottom: 18px;
  padding: 14px 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f8fafc;
}

.switch-group-title {
  color: #303133;
  font-weight: 600;
}

.qr-preview {
  margin-left: 100px;
}

.qr-preview img {
  width: 160px;
  height: 160px;
  object-fit: cover;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.mail-tip {
  margin-bottom: 16px;
}

.image-upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 34px;
}

.icon-config-form {
  max-width: 1180px;
}

.icon-field-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(330px, 1fr));
  column-gap: 28px;
  row-gap: 14px;
  margin-bottom: 12px;
}

.icon-config-row {
  display: flex;
  align-items: center;
  min-height: 42px;
}

.icon-config-label {
  flex: 0 0 96px;
  color: #303133;
  font-size: 14px;
}

.icon-config-actions {
  flex: 1;
  min-width: 0;
}

.inline-icon-preview {
  display: block;
  width: 42px;
  height: 42px;
  object-fit: contain;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  background: #f9fafb;
}

.inline-icon-preview.banner-preview {
  width: 112px;
  height: 50px;
  object-fit: cover;
}
</style>
