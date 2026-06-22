const DICEBEAR_EXTERNAL_PREFIX = 'https://api.dicebear.com/9.x/'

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
