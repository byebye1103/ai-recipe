import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { decodeJwt } from '@/utils/jwt'
import request from '@/api/request'
import type { ApiResult } from '@/types/api'

const TOKEN_KEY = 'saas_token'

interface ProfileVo {
  id: string
  username: string
  nickname?: string | null
  tenantId?: string | null
  tenantName?: string | null
  platformAdmin: boolean
  roles?: string[]
  perms?: string[]
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) ?? '')
  const profile = computed(() => decodeJwt(token.value))
  const userName = computed(() => profile.value?.userName || '未登录')
  const userId = computed(() => profile.value?.userId ?? '')

  /** 服务端下发的登录上下文：租户归属、平台身份与角色编码 */
  const profileInfo = ref<ProfileVo | null>(null)
  const profileLoaded = ref(false)

  const isPlatformAdmin = computed(() => profileInfo.value?.platformAdmin === true)
  const tenantName = computed(() => profileInfo.value?.tenantName ?? '')
  const roles = computed(() => profileInfo.value?.roles ?? [])
  const perms = computed(() => profileInfo.value?.perms ?? [])

  /** 是否持有任一权限标识或角色；平台管理员与超管恒通过 */
  function can(...granted: string[]): boolean {
    if (isPlatformAdmin.value || roles.value.includes('SUPER_ADMIN')) return true
    return granted.some(item => item.includes(':')
      ? perms.value.includes(item)
      : roles.value.includes(item))
  }

  function setToken(value: string) {
    token.value = value
    localStorage.setItem(TOKEN_KEY, value)
    profileLoaded.value = false
    profileInfo.value = null
  }

  /** 登录后/刷新页面时拉取当前用户上下文（租户、平台身份） */
  async function loadProfile() {
    if (!token.value || profileLoaded.value) return
    profileLoaded.value = true
    try {
      const response = await request.get<ApiResult<ProfileVo>>('/auth/me')
      profileInfo.value = response.data.data
    } catch {
      profileLoaded.value = false
    }
  }

  function logout() {
    token.value = ''
    localStorage.removeItem(TOKEN_KEY)
    profileInfo.value = null
    profileLoaded.value = false
  }

  return {
    token,
    profile,
    userName,
    userId,
    profileInfo,
    isPlatformAdmin,
    tenantName,
    roles,
    perms,
    can,
    setToken,
    loadProfile,
    logout,
  }
})
