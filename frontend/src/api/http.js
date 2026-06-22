import axios from 'axios'
import { clearStoredSession } from '../stores/auth'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 45000,
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const code = error?.response?.data?.code
    if ((code === 40001 || code === 40003 || code === 40080) && !error.config?.skipAuthRedirect) {
      clearStoredSession()
      if (window.location.pathname !== '/login') {
        const redirect = `${window.location.pathname}${window.location.search}${window.location.hash}`
        window.location.href = `/login?redirect=${encodeURIComponent(redirect)}`
      }
    }
    return Promise.reject(error)
  },
)

export function resolveApiError(error, fallback = '操作失败') {
  return error?.response?.data?.message || error?.message || fallback
}

export default http
