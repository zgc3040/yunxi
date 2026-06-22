import axios from 'axios'
import { clearStoredAdminSession } from '../stores/adminAuth'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
})

// Keep error reporting isolated so a failure of the reporting endpoint cannot report itself forever.
const errorReporter = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 5000,
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
})

function sanitizeErrorReport(error) {
  const rawMessage = error.response?.data?.message || error.message || 'Unknown error'
  return {
    errorType: `HTTP ${error.response?.status || 500}`,
    message: String(rawMessage)
      .replace(/(token|password|secret|api[_-]?key)\s*[=:]\s*[^\s,;]+/gi, '$1=[redacted]')
      .slice(0, 500),
    requestUrl: String(error.config?.url || '').split('?')[0].slice(0, 300),
    stackTrace: import.meta.env.DEV ? String(error.stack || '').slice(0, 2000) : '',
  }
}

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const code = error?.response?.data?.code
    if ((code === 40001 || code === 40003 || code === 40080) && !error.config?.skipAuthRedirect) {
      clearStoredAdminSession()
      if (window.location.pathname !== '/login') {
        const redirect = `${window.location.pathname}${window.location.search}${window.location.hash}`
        window.location.href = `/login?redirect=${encodeURIComponent(redirect)}`
      }
    }
    return Promise.reject(error)
  },
)

http.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status >= 500) {
      try {
        errorReporter.post('/admin/error-logs/report', sanitizeErrorReport(error)).catch(() => {})
      } catch (_) {}
    }
    return Promise.reject(error)
  }
)

export function resolveApiError(error, fallback = '操作失败') {
  return error?.response?.data?.message || error?.message || fallback
}

export default http
