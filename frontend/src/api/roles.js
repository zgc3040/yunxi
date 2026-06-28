import http from './http'

export function fetchRoles() {
  return http.get('/user/roles')
}

export function fetchRoleDetail(roleKey) {
  return http.get(`/user/roles/${roleKey}`)
}

export function createCustomRole(payload) {
  return http.post('/user/roles/custom', payload)
}

export function fetchCustomRoleForEdit(roleKey) {
  return http.get(`/user/roles/custom/${roleKey}`)
}

export function updateCustomRole(roleKey, payload) {
  return http.put(`/user/roles/custom/${roleKey}`, payload)
}

export function deleteCustomRole(roleKey) {
  return http.delete(`/user/roles/custom/${roleKey}`)
}

export function uploadRoleAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return http.post('/user/roles/avatar/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function fetchUserRoleConfig(roleKey) {
  return http.get(`/user/roles/${roleKey}/custom-config`)
}

export function saveUserRoleConfig(roleKey, payload) {
  return http.put(`/user/roles/${roleKey}/custom-config`, payload)
}

export function resetUserRoleConfig(roleKey) {
  return http.delete(`/user/roles/${roleKey}/custom-config`)
}
