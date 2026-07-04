import { http, type ApiResult } from './http';
import { encryptPasswordFields } from '@/utils/passwordCrypto';

export interface CaptchaResponse {
  captchaId: string;
  imageBase64: string;
}

export interface AuthUser {
  id: number;
  username: string;
  mobile?: string;
  email?: string;
  nickname: string;
  avatarUrl?: string;
  memberLevel: string;
  isMember?: number;
  isAgent?: number;
  memberExpireTime?: string;
  remainGenerateCount: number;
  alipayRealName?: string;
  alipayAccount?: string;
}

export interface AuthResponse {
  token: string;
  user: AuthUser;
}

export function getCaptcha() {
  return http.get<unknown, ApiResult<CaptchaResponse>>('/auth/captcha');
}

export async function login(data: {
  username: string;
  password: string;
  captchaId?: string;
  captchaCode?: string;
  emailCode?: string;
}) {
  return http.post<unknown, ApiResult<AuthResponse>>('/auth/login', await encryptPasswordFields(data, ['password']));
}

export function sendSmsLoginCode(data: {
  mobile: string;
  captchaId: string;
  captchaCode: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/sms/login-code', data);
}

export function sendSmsRegisterCode(data: {
  mobile: string;
  captchaId?: string;
  captchaCode?: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/sms/register-code', data);
}

export function mobileLogin(data: {
  mobile: string;
  smsCode: string;
  password?: string;
  confirmPassword?: string;
  captchaId?: string;
  captchaCode?: string;
}) {
  return http.post<unknown, ApiResult<AuthResponse>>('/auth/mobile/login', data);
}

export async function mobileRegister(data: {
  mobile: string;
  smsCode: string;
  password: string;
  confirmPassword: string;
  inviteCode?: string;
}) {
  return http.post<unknown, ApiResult<AuthResponse>>('/auth/mobile/register', await encryptPasswordFields(data, ['password', 'confirmPassword']));
}

export function getAccountStatus(account: string) {
  return http.get<unknown, ApiResult<{ exists: boolean; email: boolean }>>('/auth/account-status', {
    params: { account }
  });
}

export function sendEmailRegisterCode(data: {
  email: string;
  captchaId?: string;
  captchaCode?: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/email/register-code', data);
}

export function sendResetPasswordCode(data: {
  email: string;
  captchaId: string;
  captchaCode: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/email/reset-password-code', data);
}

export function sendSmsResetPasswordCode(data: {
  mobile: string;
  captchaId: string;
  captchaCode: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/sms/reset-password-code', data);
}

export async function resetPassword(data: {
  email: string;
  emailCode: string;
  newPassword: string;
  confirmPassword: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/reset-password', await encryptPasswordFields(data, ['newPassword', 'confirmPassword']));
}

export async function mobileResetPassword(data: {
  mobile: string;
  smsCode: string;
  newPassword: string;
  confirmPassword: string;
}) {
  return http.post<unknown, ApiResult<null>>('/auth/mobile/reset-password', await encryptPasswordFields(data, ['newPassword', 'confirmPassword']));
}

export async function register(data: {
  username: string;
  password: string;
  confirmPassword: string;
  captchaId: string;
  captchaCode: string;
}) {
  return http.post<unknown, ApiResult<AuthResponse>>('/auth/register', await encryptPasswordFields(data, ['password', 'confirmPassword']));
}

export async function emailRegister(data: {
  email: string;
  emailCode: string;
  password: string;
  confirmPassword: string;
  captchaId?: string;
  captchaCode?: string;
  inviteCode?: string;
}) {
  return http.post<unknown, ApiResult<AuthResponse>>('/auth/email/register', await encryptPasswordFields(data, ['password', 'confirmPassword']));
}

export function logout() {
  return http.post<unknown, ApiResult<null>>('/auth/logout');
}
