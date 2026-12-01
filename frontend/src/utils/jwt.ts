export interface JwtProfile {
  userId: string
  userName: string
}

export function decodeJwt(token: string): JwtProfile | null {
  try {
    const payload = token.split('.')[1]
    if (!payload) return null
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const bytes = Uint8Array.from(atob(normalized), (char) => char.charCodeAt(0))
    const claims = JSON.parse(new TextDecoder().decode(bytes)) as { sub?: string; userName?: string }
    return { userId: claims.sub ?? '', userName: claims.userName ?? '' }
  } catch {
    return null
  }
}
