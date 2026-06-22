import http from './http'

export function fetchInvitationSummary() {
  return http.get('/user/invitations/summary')
}

export function bindInviteCode(inviteCode) {
  return http.post('/user/invitations/bind', { inviteCode })
}

export function fetchInvitationRecords() {
  return http.get('/user/invitations/records')
}
