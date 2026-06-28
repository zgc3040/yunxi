import http from './http'

export function fetchVisibleStickerPacks() {
  return http.get('/public/stickers/packs')
}

export function fetchStickersInPack(packId) {
  return http.get(`/public/stickers/packs/${packId}`)
}

export function getPublicStickerPackCoverUrl(packId) {
  return `/api/public/stickers/packs/${packId}/cover`
}

export function getPublicStickerImageUrl(stickerId) {
  return `/api/public/stickers/${stickerId}/image`
}

// User's default sticker pack (auto-created if not exists)
export function fetchMyPack() {
  return http.get('/user/stickers/my-pack')
}

export function uploadUserSticker(packId, file, displayName) {
  const formData = new FormData()
  formData.append('file', file)
  if (displayName) {
    formData.append('displayName', displayName)
  }
  return http.post(`/user/stickers/packs/${packId}/stickers`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function renameUserSticker(stickerId, displayName) {
  return http.patch(`/user/stickers/stickers/${stickerId}`, { displayName })
}

export function deleteUserSticker(stickerId) {
  return http.delete(`/user/stickers/stickers/${stickerId}`)
}

export function setActiveStickerPack(packId) {
  return http.put('/user/stickers/active-pack', { packId })
}

export function getUserStickerImageUrl(stickerId) {
  return `/api/user/stickers/stickers/${stickerId}/image`
}
