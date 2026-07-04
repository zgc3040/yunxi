import { http, type ApiResult } from './http';

export interface MemberPackage {
  id: number;
  packageType: 'MEMBER' | 'AGENT';
  name: string;
  description: string;
  price: number;
  originalPrice?: number;
  generateCount: number;
  validDays: number;
  giftMemberDays?: number | null;
  commissionRate?: number | null;
  badgeText?: string;
  rightBadgeText?: string;
}

export function getMemberPackages() {
  return http.get<unknown, ApiResult<MemberPackage[]>>('/member/packages');
}

export function getAgentPackages() {
  return http.get<unknown, ApiResult<MemberPackage[]>>('/member/agent-packages');
}
