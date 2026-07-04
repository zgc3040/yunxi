import { http, type ApiResult, type PageResponse } from './http';

export interface AdminLoginResponse {
  token: string;
  username: string;
}

export interface DashboardStats {
  totalUsers: number;
  todayNewUsers: number;
  totalMembers: number;
  totalTools: number;
  totalGenerations: number;
  successGenerations: number;
  totalTokenUsage: number;
}

export interface AdminUser {
  id: number;
  username: string;
  nickname: string;
  email?: string;
  mobile?: string;
  memberLevel: string;
  memberPackageId?: number;
  isMember: number;
  memberExpireTime?: string;
  agentLevel?: string;
  agentPackageId?: number;
  isAgent?: number;
  agentExpireTime?: string;
  remainGenerateCount: number;
  totalGenerateCount: number;
  status: number;
  createdAt: string;
}

export interface AdminTool {
  id: number;
  code: string;
  name: string;
  description: string;
  icon: string;
  category: string;
  categoryName?: string;
  modelCode?: string;
  modelName?: string;
  inputSchema: string;
  promptTemplate: string;
  sortOrder: number;
  enabled: number;
}

export interface AdminToolCategory {
  id: number;
  code: string;
  name: string;
  description?: string;
  modelCode?: string;
  modelName?: string;
  sortOrder: number;
  enabled: number;
}

export interface AdminModel {
  id: number;
  code: string;
  name: string;
  provider: string;
  modelName: string;
  baseUrl?: string;
  apiKey?: string;
  apiKeyConfigured?: boolean;
  apiKeyEnv?: string;
  temperature?: number;
  maxTokens?: number;
  systemPrompt?: string;
  sortOrder: number;
  enabled: number;
}

export interface AdminModelTestResult {
  available: boolean;
  message: string;
  modelName?: string;
}

export interface AdminProvider {
  id: number;
  code: string;
  name: string;
  baseUrl?: string;
  apiKeyEnv?: string;
  sortOrder: number;
  enabled: number;
}

export interface AdminProfile {
  username: string;
}

export interface AdminMemberPackage {
  id: number;
  packageType: 'MEMBER' | 'AGENT';
  name: string;
  description?: string;
  price: number;
  originalPrice?: number;
  generateCount: number;
  validDays: number;
  giftMemberDays?: number | null;
  commissionRate?: number | null;
  badgeText?: string;
  rightBadgeText?: string;
  sortOrder: number;
  enabled: number;
}

export interface AdminGeneration {
  id: number;
  userId: number;
  username: string;
  toolCode: string;
  toolName?: string;
  title: string;
  status: string;
  tokenUsage: number;
  createdAt: string;
}

export interface AdminContentPage {
  code: string;
  title: string;
  content: string;
}

export interface AdminCustomerServiceConfig {
  qrUrl: string;
  serviceTime: string;
  tip: string;
}

export interface AdminMailConfig {
  host: string;
  port: number;
  username: string;
  password?: string;
  fromAddress: string;
  senderName: string;
  smtpAuth: number;
  starttlsEnable: number;
  sslEnable: number;
  codeExpireMinutes: number;
  passwordConfigured?: boolean;
}

export interface AdminSmsConfig {
  enabled: number;
  provider?: string;
  endpoint?: string;
  accessKeyId?: string;
  accessKeySecret?: string;
  accessKeySecretConfigured?: boolean;
  signName: string;
  templateCode?: string;
  loginTemplateCode?: string;
  changeMobileTemplateCode?: string;
  resetPasswordTemplateCode?: string;
  bindMobileTemplateCode?: string;
  verifyMobileTemplateCode?: string;
  codeExpireMinutes: number;
}

export interface AdminMailTemplate {
  id?: number;
  name?: string;
  templateType?: string;
  subject: string;
  content: string;
  enabled?: number;
}

export interface AdminMailSendResult {
  total: number;
  success: number;
  failed: number;
}

export interface AdminUiIconConfig {
  customerServiceIcon: string;
  settingsIcon: string;
  feedbackIcon: string;
  loginLogoUrl: string;
  passwordLoginEnabled: boolean;
  mobileLoginEnabled: boolean;
  wechatLoginEnabled: boolean;
  wechatLoginIcon: string;
  accountLoginIcon: string;
  mobileLoginIcon: string;
  tabHomeIcon: string;
  tabTemplateIcon: string;
  tabHistoryIcon: string;
  tabProfileIcon: string;
  generateLoadingIcon: string;
  wechatPayIcon: string;
  alipayIcon: string;
  copyIcon: string;
  memberPromoIcon: string;
  agentPromoIcon: string;
  agentRewardOrderIcon: string;
  agentIncomeIcon: string;
  agentCustomersIcon: string;
  agentInviteIcon: string;
  homeHeroImage: string;
  homeArticleCardEnabled: boolean;
  homeLinkCardEnabled: boolean;
  homeCopyCardEnabled: boolean;
  homeArticleCardImage: string;
  homeLinkCardImage: string;
  homeCopyCardImage: string;
}

export interface AdminFeedback {
  id: number;
  userId?: number;
  username?: string;
  feedbackType: string;
  content: string;
  contact?: string;
  status: string;
  createdAt: string;
}

export interface AdminAnnouncement {
  id: number;
  title: string;
  content: string;
  enabled: number;
  sortOrder: number;
  createdAt: string;
  updatedAt?: string;
}

export interface AdminTutorialCategory {
  id: number;
  name: string;
  sortOrder: number;
  enabled: number;
  createdAt?: string;
}

export interface AdminTutorialArticle {
  id: number;
  categoryId?: number;
  categoryName?: string;
  title: string;
  summary?: string;
  coverUrl?: string;
  content: string;
  viewCount: number;
  enabled: number;
  sortOrder: number;
  createdAt: string;
  updatedAt?: string;
}

export interface AdminArticleChannel {
  id: number;
  name: string;
  hot: number;
  sortOrder: number;
  enabled: number;
  createdAt?: string;
}

export interface AdminPaymentConfig {
  wechatH5Enabled: number;
  wechatAppId?: string;
  wechatMchId?: string;
  wechatNotifyUrl?: string;
  wechatPrivateKeyPath?: string;
  wechatApiV3Key?: string;
  alipayH5Enabled: number;
  alipayAppId?: string;
  alipayGatewayUrl?: string;
  alipayNotifyUrl?: string;
  alipayPrivateKey?: string;
  alipayPublicKey?: string;
}

export interface AdminPaymentOrder {
  id: number;
  orderNo: string;
  userId: number;
  username?: string;
  packageType: 'MEMBER' | 'AGENT';
  packageName: string;
  payMethod: 'WECHAT' | 'ALIPAY';
  amount: number;
  status: string;
  thirdTradeNo?: string;
  payUrl?: string;
  paidAt?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface AdminPaymentReport {
  totalOrders: number;
  pendingOrders: number;
  paidOrders: number;
  refundOrders: number;
  totalAmount: number;
  todayAmount: number;
  wechatAmount: number;
  alipayAmount: number;
}

export interface AdminWithdrawal {
  id: number;
  orderNo: string;
  userId: number;
  username?: string;
  realName: string;
  account: string;
  amount: number;
  actualAmount: number;
  status: 'PENDING_REVIEW' | 'PENDING_PAYMENT' | 'SUCCESS';
  createdAt: string;
  updatedAt?: string;
}

export interface AdminAgent {
  id: number;
  username: string;
  nickname?: string;
  mobile?: string;
  email?: string;
  agentPackageId?: number;
  agentLevel?: string;
  agentExpireTime?: string;
  totalCustomers: number;
  totalIncome: number;
  developerIncome: number;
  createdAt?: string;
}

export interface AdminAgentRewardRule {
  id?: string;
  enabled: number;
  customerThreshold: number;
  developerIncomeThreshold: number;
  rewardAmount: number;
  displayName: string;
  remark: string;
}

export interface AdminAgentRewardConfig extends AdminAgentRewardRule {
  rules?: AdminAgentRewardRule[];
}

export function login(data: { username: string; password: string }) {
  return http.post<unknown, ApiResult<AdminLoginResponse>>('/admin/auth/login', data);
}

export function getAdminProfile() {
  return http.get<unknown, ApiResult<AdminProfile>>('/admin/auth/profile');
}

export function updateAdminProfile(data: { username: string; oldPassword?: string; newPassword?: string }) {
  return http.put<unknown, ApiResult<AdminProfile>>('/admin/auth/profile', data);
}

export function getStats() {
  return http.get<unknown, ApiResult<DashboardStats>>('/admin/dashboard/stats');
}

export function getUsers(params: { page: number; pageSize: number; keyword?: string; identityType?: 'ALL' | 'MEMBER' | 'AGENT' | 'NON_MEMBER' }) {
  return http.get<unknown, ApiResult<PageResponse<AdminUser>>>('/admin/users', { params });
}

export function getAgents(params: { page: number; pageSize: number; keyword?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminAgent>>>('/admin/agents', { params });
}

export function createAgentReward(id: number | null, data: { amount: number; displayName?: string; remark?: string; allAgents?: number }) {
  if (data.allAgents === 1) {
    return http.post<unknown, ApiResult<null>>('/admin/agents/rewards', data);
  }
  return http.post<unknown, ApiResult<null>>(`/admin/agents/${id}/rewards`, data);
}

export function updateAgent(id: number, data: { isAgent: number; agentPackageId?: number | null }) {
  return http.put<unknown, ApiResult<null>>(`/admin/agents/${id}`, data);
}

export function getAgentRewardConfig() {
  return http.get<unknown, ApiResult<AdminAgentRewardConfig>>('/admin/agents/reward-config');
}

export function updateAgentRewardConfig(data: AdminAgentRewardConfig) {
  return http.put<unknown, ApiResult<AdminAgentRewardConfig>>('/admin/agents/reward-config', data);
}

export function createUser(data: {
  username: string;
  nickname?: string;
  password?: string;
  memberLevel: string;
  memberPackageId?: number | null;
  isMember: number;
  memberExpireTime?: string;
  agentLevel?: string;
  agentPackageId?: number | null;
  isAgent?: number;
  agentExpireTime?: string;
  remainGenerateCount: number;
  status: number;
}) {
  return http.post<unknown, ApiResult<number>>('/admin/users', data);
}

export function updateUser(id: number, data: {
  username: string;
  nickname?: string;
  password?: string;
  memberLevel: string;
  memberPackageId?: number | null;
  isMember: number;
  memberExpireTime?: string;
  agentLevel?: string;
  agentPackageId?: number | null;
  isAgent?: number;
  agentExpireTime?: string;
  remainGenerateCount: number;
  status: number;
}) {
  return http.put<unknown, ApiResult<null>>(`/admin/users/${id}`, data);
}

export function updateUserStatus(id: number, status: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/users/${id}/status`, { status });
}

export function deleteUser(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/users/${id}`);
}

export function batchDeleteUsers(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/users/batch-delete', { ids });
}

export function getTools(params: { page: number; pageSize: number; keyword?: string; category?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminTool>>>('/admin/tools', { params });
}

export function createTool(data: Omit<AdminTool, 'id' | 'modelName'>) {
  return http.post<unknown, ApiResult<number>>('/admin/tools', data);
}

export function updateTool(id: number, data: Omit<AdminTool, 'id' | 'modelName'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/tools/${id}`, data);
}

export function updateToolEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/tools/${id}/enabled`, { enabled });
}

export function deleteTool(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/tools/${id}`);
}

export function batchDeleteTools(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/tools/batch-delete', { ids });
}

export function getToolCategories() {
  return http.get<unknown, ApiResult<AdminToolCategory[]>>('/admin/tool-categories');
}

export function createToolCategory(data: Omit<AdminToolCategory, 'id'>) {
  return http.post<unknown, ApiResult<number>>('/admin/tool-categories', data);
}

export function updateToolCategory(id: number, data: Omit<AdminToolCategory, 'id'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/tool-categories/${id}`, data);
}

export function updateToolCategoryEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/tool-categories/${id}/enabled`, { enabled });
}

export function updateToolCategoryModel(id: number, modelCode: string) {
  return http.patch<unknown, ApiResult<null>>(`/admin/tool-categories/${id}/model`, { modelCode });
}

export function deleteToolCategory(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/tool-categories/${id}`);
}

export function getModels() {
  return http.get<unknown, ApiResult<AdminModel[]>>('/admin/models');
}

export function getProviders() {
  return http.get<unknown, ApiResult<AdminProvider[]>>('/admin/providers');
}

export function createProvider(data: Omit<AdminProvider, 'id'>) {
  return http.post<unknown, ApiResult<number>>('/admin/providers', data);
}

export function updateProvider(id: number, data: Omit<AdminProvider, 'id'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/providers/${id}`, data);
}

export function deleteProvider(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/providers/${id}`);
}

export function createModel(data: Omit<AdminModel, 'id'>) {
  return http.post<unknown, ApiResult<number>>('/admin/models', data);
}

export function updateModel(id: number, data: Omit<AdminModel, 'id'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/models/${id}`, data);
}

export function testModel(data: Omit<AdminModel, 'id'> & { id?: number }) {
  return http.post<unknown, ApiResult<AdminModelTestResult>>('/admin/models/test', data);
}

export function updateModelEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/models/${id}/enabled`, { enabled });
}

export function deleteModel(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/models/${id}`);
}

export function batchDeleteModels(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/models/batch-delete', { ids });
}

export function getMemberPackages(params: { page: number; pageSize: number; keyword?: string; packageType?: 'MEMBER' | 'AGENT' }) {
  return http.get<unknown, ApiResult<PageResponse<AdminMemberPackage>>>('/admin/members/packages', { params });
}

export function getFreeTrialGenerateCount() {
  return http.get<unknown, ApiResult<{ count: number }>>('/admin/members/free-trial');
}

export function updateFreeTrialGenerateCount(count: number) {
  return http.put<unknown, ApiResult<{ count: number }>>('/admin/members/free-trial', { count });
}

export function createMemberPackage(data: Omit<AdminMemberPackage, 'id'>) {
  return http.post<unknown, ApiResult<number>>('/admin/members/packages', data);
}

export function updateMemberPackage(id: number, data: Omit<AdminMemberPackage, 'id'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/members/packages/${id}`, data);
}

export function updateMemberPackageEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/members/packages/${id}/enabled`, { enabled });
}

export function batchDeleteMemberPackages(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/members/packages/batch-delete', { ids });
}

export function getGenerations(params: { page: number; pageSize: number; keyword?: string; status?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminGeneration>>>('/admin/generations', { params });
}

export function batchDeleteGenerations(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/generations/batch-delete', { ids });
}

export function getAnnouncements(params: { page: number; pageSize: number; keyword?: string; enabled?: number | '' }) {
  return http.get<unknown, ApiResult<PageResponse<AdminAnnouncement>>>('/admin/announcements', { params });
}

export function createAnnouncement(data: Omit<AdminAnnouncement, 'id' | 'createdAt' | 'updatedAt'>) {
  return http.post<unknown, ApiResult<number>>('/admin/announcements', data);
}

export function updateAnnouncement(id: number, data: Omit<AdminAnnouncement, 'id' | 'createdAt' | 'updatedAt'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/announcements/${id}`, data);
}

export function updateAnnouncementEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/announcements/${id}/enabled`, { enabled });
}

export function deleteAnnouncement(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/announcements/${id}`);
}

export function batchDeleteAnnouncements(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/announcements/batch-delete', { ids });
}

export function getTutorialCategories() {
  return http.get<unknown, ApiResult<AdminTutorialCategory[]>>('/admin/tutorial/categories');
}

export function createTutorialCategory(data: Omit<AdminTutorialCategory, 'id' | 'createdAt'>) {
  return http.post<unknown, ApiResult<number>>('/admin/tutorial/categories', data);
}

export function updateTutorialCategory(id: number, data: Omit<AdminTutorialCategory, 'id' | 'createdAt'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/tutorial/categories/${id}`, data);
}

export function deleteTutorialCategory(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/tutorial/categories/${id}`);
}

export function getTutorialArticles(params: { page: number; pageSize: number; keyword?: string; categoryId?: number | ''; enabled?: number | '' }) {
  return http.get<unknown, ApiResult<PageResponse<AdminTutorialArticle>>>('/admin/tutorial/articles', { params });
}

export function createTutorialArticle(data: Omit<AdminTutorialArticle, 'id' | 'categoryName' | 'viewCount' | 'createdAt' | 'updatedAt'>) {
  return http.post<unknown, ApiResult<number>>('/admin/tutorial/articles', data);
}

export function updateTutorialArticle(id: number, data: Omit<AdminTutorialArticle, 'id' | 'categoryName' | 'viewCount' | 'createdAt' | 'updatedAt'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/tutorial/articles/${id}`, data);
}

export function updateTutorialArticleEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/tutorial/articles/${id}/enabled`, { enabled });
}

export function deleteTutorialArticle(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/tutorial/articles/${id}`);
}

export function getArticleChannels() {
  return http.get<unknown, ApiResult<AdminArticleChannel[]>>('/admin/article-channels');
}

export function createArticleChannel(data: Omit<AdminArticleChannel, 'id' | 'createdAt'>) {
  return http.post<unknown, ApiResult<number>>('/admin/article-channels', data);
}

export function updateArticleChannel(id: number, data: Omit<AdminArticleChannel, 'id' | 'createdAt'>) {
  return http.put<unknown, ApiResult<null>>(`/admin/article-channels/${id}`, data);
}

export function updateArticleChannelEnabled(id: number, enabled: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/article-channels/${id}/enabled`, { enabled });
}

export function deleteArticleChannel(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/article-channels/${id}`);
}

export function getPaymentConfig() {
  return http.get<unknown, ApiResult<AdminPaymentConfig>>('/admin/payment/config');
}

export function updatePaymentConfig(data: AdminPaymentConfig) {
  return http.put<unknown, ApiResult<AdminPaymentConfig>>('/admin/payment/config', data);
}

export function getPaymentOrders(params: { page: number; pageSize: number; keyword?: string; status?: string; payMethod?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminPaymentOrder>>>('/admin/payment/orders', { params });
}

export function deletePaymentOrder(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/payment/orders/${id}`);
}

export function batchDeletePaymentOrders(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/payment/orders/batch-delete', { ids });
}

export function getPaymentRefunds(params: { page: number; pageSize: number; keyword?: string; status?: string; payMethod?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminPaymentOrder>>>('/admin/payment/refunds', { params });
}

export function getPaymentReport() {
  return http.get<unknown, ApiResult<AdminPaymentReport>>('/admin/payment/report');
}

export function getWithdrawals(params: { page: number; pageSize: number; keyword?: string; status?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminWithdrawal>>>('/admin/payment/withdrawals', { params });
}

export function updateWithdrawalStatus(id: number, status: string) {
  return http.put<unknown, ApiResult<null>>(`/admin/payment/withdrawals/${id}/status`, { status });
}

export function updateWithdrawalStatuses(ids: number[], status: string) {
  return http.post<unknown, ApiResult<null>>('/admin/payment/withdrawals/batch-status', { ids, status });
}

export function batchDeleteWithdrawals(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/payment/withdrawals/batch-delete', { ids });
}

export function exportPendingWithdrawalExcel() {
  return http.get<unknown, Blob>('/admin/payment/withdrawals/export', { responseType: 'blob' });
}

export type AdminContentCode = 'TERMS' | 'PRIVACY' | 'AGENT_NOTICE' | 'PAYMENT_AGREEMENT' | 'WITHDRAWAL_RULES' | 'REWARD_RULES' | 'GENERATE_RESULT_HINT';

export function getAdminContent(code: AdminContentCode) {
  return http.get<unknown, ApiResult<AdminContentPage>>(`/admin/content/${code}`);
}

export function updateAdminContent(code: AdminContentCode, data: { title: string; content: string }) {
  return http.put<unknown, ApiResult<AdminContentPage>>(`/admin/content/${code}`, data);
}

export function getCustomerServiceConfig() {
  return http.get<unknown, ApiResult<AdminCustomerServiceConfig>>('/admin/support/customer-service');
}

export function updateCustomerServiceConfig(data: AdminCustomerServiceConfig) {
  return http.put<unknown, ApiResult<AdminCustomerServiceConfig>>('/admin/support/customer-service', data);
}

export function getMailConfig() {
  return http.get<unknown, ApiResult<AdminMailConfig>>('/admin/settings/mail');
}

export function updateMailConfig(data: AdminMailConfig) {
  return http.put<unknown, ApiResult<AdminMailConfig>>('/admin/settings/mail', data);
}

export function getSmsConfig() {
  return http.get<unknown, ApiResult<AdminSmsConfig>>('/admin/settings/sms');
}

export function updateSmsConfig(data: AdminSmsConfig) {
  return http.put<unknown, ApiResult<AdminSmsConfig>>('/admin/settings/sms', data);
}

export function getMailTemplate() {
  return http.get<unknown, ApiResult<AdminMailTemplate>>('/admin/settings/mail-template');
}

export function updateMailTemplate(data: AdminMailTemplate) {
  return http.put<unknown, ApiResult<AdminMailTemplate>>('/admin/settings/mail-template', data);
}

export function getMailTemplates(templateType: string) {
  return http.get<unknown, ApiResult<AdminMailTemplate[]>>('/admin/settings/mail-templates', { params: { templateType } });
}

export function createMailTemplate(data: AdminMailTemplate) {
  return http.post<unknown, ApiResult<AdminMailTemplate>>('/admin/settings/mail-templates', data);
}

export function updateMailTemplateById(id: number, data: AdminMailTemplate) {
  return http.put<unknown, ApiResult<AdminMailTemplate>>(`/admin/settings/mail-templates/${id}`, data);
}

export function activateMailTemplate(id: number) {
  return http.patch<unknown, ApiResult<null>>(`/admin/settings/mail-templates/${id}/active`);
}

export function deleteMailTemplate(id: number) {
  return http.delete<unknown, ApiResult<null>>(`/admin/settings/mail-templates/${id}`);
}

export function sendCustomMail(data: {
  targetType: string;
  singleEmails?: string;
  subject: string;
  content: string;
}) {
  return http.post<unknown, ApiResult<AdminMailSendResult>>('/admin/settings/mail-send', data);
}

export function getUiIconConfig() {
  return http.get<unknown, ApiResult<AdminUiIconConfig>>('/admin/settings/ui-icons');
}

export function updateUiIconConfig(data: AdminUiIconConfig) {
  return http.put<unknown, ApiResult<AdminUiIconConfig>>('/admin/settings/ui-icons', data);
}

export function uploadImage(file: File) {
  const formData = new FormData();
  formData.append('file', file);
  return http.post<unknown, ApiResult<{ url: string }>>('/admin/upload/image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
}

export function getFeedback(params: { page: number; pageSize: number; keyword?: string; status?: string }) {
  return http.get<unknown, ApiResult<PageResponse<AdminFeedback>>>('/admin/feedback', { params });
}

export function updateFeedbackStatus(id: number, status: string) {
  return http.patch<unknown, ApiResult<null>>(`/admin/feedback/${id}/status`, { status });
}

export function batchDeleteFeedback(ids: number[]) {
  return http.post<unknown, ApiResult<null>>('/admin/feedback/batch-delete', { ids });
}
