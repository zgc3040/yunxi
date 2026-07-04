import { http, type ApiResult } from './http';

export interface ContentPage {
  code: string;
  title: string;
  content: string;
}

export interface PageResponse<T> {
  page: number;
  pageSize: number;
  total: number;
  records: T[];
}

export interface CustomerServiceConfig {
  qrUrl: string;
  serviceTime: string;
  tip: string;
}

export interface UiIconConfig {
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

export interface Announcement {
  id: number;
  title: string;
  content: string;
  enabled: number;
  sortOrder: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface TutorialCategory {
  id: number;
  name: string;
  sortOrder: number;
  enabled: number;
}

export interface TutorialArticle {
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

export interface ArticleChannel {
  id: number;
  name: string;
  hot: number;
  sortOrder: number;
  enabled: number;
}

export type ContentCode = 'TERMS' | 'PRIVACY' | 'TUTORIAL' | 'AGENT_NOTICE' | 'PAYMENT_AGREEMENT' | 'WITHDRAWAL_RULES' | 'REWARD_RULES' | 'GENERATE_RESULT_HINT';

export function getContent(code: ContentCode) {
  return http.get<unknown, ApiResult<ContentPage>>(`/content/${code}`);
}

export function getCustomerServiceConfig() {
  return http.get<unknown, ApiResult<CustomerServiceConfig>>('/support/customer-service');
}

export function getUiIconConfig() {
  return http.get<unknown, ApiResult<UiIconConfig>>('/settings/ui-icons');
}

export function getActiveAnnouncement() {
  return http.get<unknown, ApiResult<Announcement | null>>('/announcements/active');
}

export function getTutorialCategories() {
  return http.get<unknown, ApiResult<TutorialCategory[]>>('/tutorial/categories');
}

export function getTutorialArticles(params: { page: number; pageSize: number; keyword?: string; categoryId?: number }) {
  return http.get<unknown, ApiResult<PageResponse<TutorialArticle>>>('/tutorial/articles', { params });
}

export function getTutorialArticle(id: number) {
  return http.get<unknown, ApiResult<TutorialArticle>>(`/tutorial/articles/${id}`);
}

export function getArticleChannels() {
  return http.get<unknown, ApiResult<ArticleChannel[]>>('/article-channels');
}

export function submitFeedback(data: { feedbackType: string; content: string; contact?: string }) {
  return http.post<unknown, ApiResult<number>>('/feedback', data);
}
