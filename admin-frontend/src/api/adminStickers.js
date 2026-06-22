import http from './http'

export function fetchStickers(packId) {
  const params = packId ? { packId } : {}
  return http.get('/admin/stickers', { params })
}

export function createSticker(payload) {
  return http.post('/admin/stickers', payload)
}

export function updateSticker(id, payload) {
  return http.put(`/admin/stickers/${id}`, payload)
}

export function uploadStickerImage(id, file) {
  const formData = new FormData()
  formData.append('file', file)
  return http.post(`/admin/stickers/${id}/image`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function updateStickerEnabled(id, enabled) {
  return http.put(`/admin/stickers/${id}/enabled`, { enabled })
}

export function deleteSticker(id) {
  return http.delete(`/admin/stickers/${id}`)
}

export function getStickerImageUrl(id) {
  return `/api/admin/stickers/${id}/image`
}
