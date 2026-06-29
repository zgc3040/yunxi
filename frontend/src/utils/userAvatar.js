const USER_AVATAR_SEEDS = ['1003', '1001', '1002']
const DICEBEAR_BASE_URL = '/avatar/notionists/svg'
const DICEBEAR_EXTERNAL_PREFIX = 'https://api.dicebear.com/9.x/'

function hashText(value) {
  return String(value).split('').reduce((hash, char) => {
    return (hash * 31 + char.charCodeAt(0)) >>> 0
  }, 0)
}

export function resolveUserAvatarUrl(user) {
  const identity = user?.id || user?.userId || user?.phone || user?.nickname || 'default-user'
  const seed = USER_AVATAR_SEEDS[hashText(identity) % USER_AVATAR_SEEDS.length]

  return `${DICEBEAR_BASE_URL}?seed=${seed}`
}

/**
 * 将 DiceBear 外部 URL 转为本地代理路径，确保国内可访问。
 * 非 DiceBear URL 原样返回。
 */
export function resolveAvatarUrl(url) {
  if (!url) return ''
  if (url.startsWith(DICEBEAR_EXTERNAL_PREFIX)) {
    return '/avatar/' + url.slice(DICEBEAR_EXTERNAL_PREFIX.length)
  }
  return url
}

export function resolveUserDisplayName(user) {
  return user?.displayName || user?.nickname || '用户'
}
