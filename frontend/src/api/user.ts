import { http, type ApiResult } from './http';
import type { AuthUser } from './auth';
import { encryptPasswordFields } from '@/utils/passwordCrypto';

export interface ProfileMenu {
  code: string;
  name: string;
  icon?: string;
  actionType: 'ROUTE' | 'LINK' | 'CUSTOMER_SERVICE';
  actionValue?: string;
}

export interface UserCenter {
  user?: AuthUser;
  menus: ProfileMenu[];
  agent?: AgentCenter;
}

export interface AgentCenter {
  active: number;
  level?: string;
  expireTime?: string;
  withdrawableIncome: number | string;
  totalCustomers: number;
  totalWithdraw: number | string;
  totalIncome: number | string;
}

export interface AgentInvite {
  inviteCode: string;
}

export interface AgentIncomeRecord {
  id: number;
  orderNo: string;
  buyerUserId: number;
  buyerAccount: string;
  packageName: string;
  orderAmount: number | string;
  commissionRate: number | string;
  commissionAmount: number | string;
  status: 'SETTLED' | 'PENDING';
  createdAt?: string;
  platformReward?: number;
  remark?: string;
}

export interface AgentIncomeSummary {
  totalIncome: number | string;
  withdrawableIncome: number | string;
  withdrawnIncome: number | string;
  records: AgentIncomeRecord[];
}

export interface AgentRewardOrdersSummary {
  totalOrders: number;
  totalOrderAmount: number | string;
  totalRewardAmount: number | string;
  records: AgentIncomeRecord[];
}

export interface AgentFanRecord {
  userId: number;
  account: string;
  nickname?: string;
  avatarUrl?: string;
  isMember: number;
  isAgent: number;
  memberLevel?: string;
  createdAt?: string;
  paidOrderCount: number;
  totalOrderAmount: number | string;
  totalCommissionAmount: number | string;
}

export interface AgentFansSummary {
  totalFans: number;
  paidFans: number;
  totalOrderAmount: number | string;
  totalCommissionAmount: number | string;
  records: AgentFanRecord[];
}

export interface AgentCustomersSummary {
  totalCustomers: number;
  paidCustomers: number;
  totalOrderAmount: number | string;
  totalCommissionAmount: number | string;
  records: AgentFanRecord[];
}

export interface WithdrawalOrder {
  id: number;
  orderNo: string;
  amount: number | string;
  actualAmount: number | string;
  status: 'PENDING_REVIEW' | 'PENDING_PAYMENT' | 'SUCCESS';
  createdAt?: string;
}

export interface WithdrawalSummary {
  withdrawableIncome: number | string;
  alipayRealName?: string;
  alipayAccount?: string;
  records: WithdrawalOrder[];
}

export function getProfile() {
  return http.get<unknown, ApiResult<AuthUser>>('/user/profile');
}

export function getUserCenter() {
  return http.get<unknown, ApiResult<UserCenter>>('/user/center');
}

export function getAgentInvite() {
  return http.get<unknown, ApiResult<AgentInvite>>('/user/agent/invite');
}

export function getAgentIncome(params: { status?: string; timeRange?: string }) {
  return http.get<unknown, ApiResult<AgentIncomeSummary>>('/user/agent/income', { params });
}

export function getAgentFans(params: { status?: string }) {
  return http.get<unknown, ApiResult<AgentFansSummary>>('/user/agent/fans', { params });
}

export function getAgentCustomers() {
  return http.get<unknown, ApiResult<AgentCustomersSummary>>('/user/agent/customers');
}

export function getAgentRewardOrders(params: { status?: string; timeRange?: string }) {
  return http.get<unknown, ApiResult<AgentRewardOrdersSummary>>('/user/agent/reward-orders', { params });
}

export async function changePassword(data: { oldPassword: string; newPassword: string; confirmPassword: string }) {
  return http.put<unknown, ApiResult<null>>('/user/password', await encryptPasswordFields(data, ['oldPassword', 'newPassword', 'confirmPassword']));
}

export function updateNickname(data: { nickname: string }) {
  return http.put<unknown, ApiResult<AuthUser>>('/user/nickname', data);
}

export function updateUsername(data: { username: string }) {
  return http.put<unknown, ApiResult<AuthUser>>('/user/username', data);
}

export function updateAvatar(file: File) {
  const formData = new FormData();
  formData.append('file', file);
  return http.post<unknown, ApiResult<AuthUser>>('/user/avatar', formData);
}

export function sendBindEmailCode(data: { email: string }) {
  return http.post<unknown, ApiResult<null>>('/user/email-code', data);
}

export function bindEmail(data: { email: string; emailCode: string }) {
  return http.put<unknown, ApiResult<AuthUser>>('/user/email', data);
}

export function sendBindMobileCode(data: { mobile: string; captchaId: string; captchaCode: string }) {
  return http.post<unknown, ApiResult<null>>('/user/mobile-code', data);
}

export function bindMobile(data: { mobile: string; smsCode: string; captchaId: string; captchaCode: string }) {
  return http.put<unknown, ApiResult<AuthUser>>('/user/mobile', data);
}

export function updateAlipayAccount(data: { realName: string; account: string }) {
  return http.put<unknown, ApiResult<AuthUser>>('/user/alipay-account', data);
}

export function getWithdrawals(params?: { all?: boolean }) {
  return http.get<unknown, ApiResult<WithdrawalSummary>>('/user/withdrawals', { params });
}

export function createWithdrawal(data: { amount: number }) {
  return http.post<unknown, ApiResult<WithdrawalSummary>>('/user/withdrawals', data);
}

export function sendUnbindEmailCode(data: { captchaId: string; captchaCode: string }) {
  return http.post<unknown, ApiResult<null>>('/user/email/unbind-code', data);
}

export function unbindEmail(data: { emailCode: string; captchaId: string; captchaCode: string }) {
  return http.delete<unknown, ApiResult<AuthUser>>('/user/email', { data });
}
