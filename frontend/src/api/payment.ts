import { http, type ApiResult } from './http';

export interface PaymentCreateRequest {
  packageId: number;
  packageType: 'MEMBER' | 'AGENT';
  payMethod: 'WECHAT' | 'ALIPAY';
  returnUrl?: string;
}

export interface PaymentCreateResponse {
  orderNo: string;
  payMethod: 'WECHAT' | 'ALIPAY';
  paymentType: 'H5';
  amount: number;
  payUrl: string;
  status: string;
}

export interface PaymentOrderStatus {
  orderNo: string;
  packageName: string;
  packageType: 'MEMBER' | 'AGENT';
  payMethod: 'WECHAT' | 'ALIPAY';
  amount: number;
  status: string;
  paidAt?: string;
}

export interface PaymentConfig {
  wechatH5Enabled: number;
  alipayH5Enabled: number;
}

export function createPaymentOrder(data: PaymentCreateRequest) {
  return http.post<unknown, ApiResult<PaymentCreateResponse>>('/payment/orders', data);
}

export function getPaymentConfig() {
  return http.get<unknown, ApiResult<PaymentConfig>>('/payment/config');
}

export function getPaymentOrderStatus(orderNo: string) {
  return http.get<unknown, ApiResult<PaymentOrderStatus>>(`/payment/orders/${orderNo}`);
}

export function syncPaymentOrderStatus(orderNo: string) {
  return http.post<unknown, ApiResult<PaymentOrderStatus>>(`/payment/orders/${orderNo}/sync`);
}
