export function sanitizeReturnTo(value: string | null, fallback: string) {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.includes('\\')) return fallback
  return value
}

export function passwordValidationMessage(password: string) {
  const characterCount = Array.from(password).length
  if (characterCount < 8 || characterCount > 64) return '密码长度须为 8–64 个字符'
  if (new TextEncoder().encode(password).length > 72) return '密码的 UTF-8 编码不能超过 72 字节'
  return null
}

export function shouldExpireSession(status: number | undefined, requestHadToken: boolean, requestUrl: string | undefined) {
  return status === 401 && requestHadToken && !requestUrl?.startsWith('/auth/')
}
