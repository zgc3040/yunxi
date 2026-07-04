import axios from 'axios';
import { TOKEN_KEY } from '@/stores/auth';

export interface ApiResult<T> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 60_000
});

const unwrapApiResponse = (response: any): any => {
  const body = response.data as ApiResult<unknown>;
  if (body && typeof body.code === 'number' && body.code !== 0) {
    if (body.code === 401) {
      localStorage.removeItem(TOKEN_KEY);
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login';
      }
    }
    return Promise.reject(body);
  }
  return body;
};

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  unwrapApiResponse,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem(TOKEN_KEY);
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);
