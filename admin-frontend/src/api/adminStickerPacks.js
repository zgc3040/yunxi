import http from './http'

export function fetchStickerPacks() {
  return http.get('/admin/sticker-packs')
}

export function createStickerPack(payload) {
  return http.post('/admin/sticker-packs', payload)
}

export function updateStickerPack(id, payload) {
  return http.put(`/admin/sticker-packs/${id}`, payload)
}

export function uploadStickerPackCover(id, file) {
  const formData = new FormData()
  formData.append('file', file)
  return http.post(`/admin/sticker-packs/${id}/cover`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function updateStickerPackEnabled(id, enabled) {
  return http.put(`/admin/sticker-packs/${id}/enabled`, { enabled })
}

export function updateStickerPackUserVisible(id, enabled) {
  return http.put(`/admin/sticker-packs/${id}/user-visible`, { enabled })
}

export function deleteStickerPack(id) {
  return http.delete(`/admin/sticker-packs/${id}`)
}

export function getStickerPackCoverUrl(id) {
  return `/api/admin/sticker-packs/${id}/cover`
}

export function importStickerPackZip(file, packName) {
  const formData = new FormData()
  formData.append('file', file)
  if (packName) formData.append('packName', packName)
  return http.post('/admin/sticker-packs/import-zip', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 300000, // 5 minutes for large zip uploads
  })
}
