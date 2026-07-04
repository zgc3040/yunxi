import axios from 'axios';
import { ADMIN_TOKEN_KEY } from '@/stores/auth';

export interface ApiResult<T> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

export interface PageResponse<T> {
  page: number;
  pageSize: number;
  total: number;
  records: T[];
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 60000
});

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(ADMIN_TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response): any => {
    if (response.config.responseType === 'blob') {
      return response.data;
    }
    const body = response.data as ApiResult<unknown>;
    if (body && typeof body.code === 'number' && body.code !== 0) {
      if (body.code === 401) {
        localStorage.removeItem(ADMIN_TOKEN_KEY);
        if (!window.location.pathname.startsWith('/login')) {
          window.location.href = '/login';
        }
      }
      return Promise.reject(body);
    }
    return body;
  },
  (error) => {
    // 安全修复：HTTP 401（Spring Security 默认返回的状态码）也要清 token 跳登录，与 frontend 一致
    if (error?.response?.status === 401) {
      localStorage.removeItem(ADMIN_TOKEN_KEY);
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);
