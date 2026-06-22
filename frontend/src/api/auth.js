import http from './http'

export function sendSmsCode(phone, captchaId = '', captchaX = 0) {
  return http.post('/user/auth/sms-code', { phone, captchaId, captchaX })
}

export function fetchCaptcha() {
  return http.get('/public/captcha')
}

export function loginWithSmsCode(phone, code, inviteCode = '') {
  return http.post('/user/auth/login', { phone, code, inviteCode })
}

export function fetchCurrentUser({ silent = false } = {}) {
  return http.get('/user/auth/me', { skipAuthRedirect: silent })
}

export function updateCurrentUserProfile(payload) {
  return http.post('/user/auth/profile', payload)
}

export function fetchCurrentQuota() {
  return http.get('/user/quota')
}

export function fetchMyDeductLogs(params = {}) {
  return http.get('/user/quota/deduct-logs', { params })
}

export function logout() {
  return http.post('/user/auth/logout')
}

export function toggleStickerEnabled(enabled) {
  return http.put('/user/auth/sticker-enabled', null, { params: { enabled } })
}

export function sendChangePhoneSmsCode(phone) {
  return http.post('/user/auth/change-phone/sms-code', { phone })
}

export function verifyChangePhone(phone, code) {
  return http.post('/user/auth/change-phone', { phone, code })
}

export function toggleYouthMode(enabled) {
  return http.put('/user/auth/youth-mode', null, { params: { enabled } })
}
