/** 图片 token：上传接口返回，业务表只存这个字符串 */
const TOKEN_PATTERN = /^img_[0-9a-f]{32}\.[a-z0-9]{2,5}$/

export function isImageToken(value: unknown): value is string {
  return typeof value === 'string' && TOKEN_PATTERN.test(value)
}

/** token -> 可访问的图片 URL；普通 URL 原样返回 */
export function resolveImageUrl(value?: string | null): string {
  if (!value) return ''
  return isImageToken(value) ? `/api/upload/image/${value}` : value
}
