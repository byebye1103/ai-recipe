import { ref } from 'vue'

export type ThemeKey = 'aurora' | 'sage' | 'ivory' | 'lavender' | 'glacier' | 'mint'

export interface ThemeOption {
  key: ThemeKey
  label: string
  /** 下拉色块预览 */
  swatch: string
}

export const themeOptions: ThemeOption[] = [
  { key: 'aurora', label: 'Aurora Glass · 极光', swatch: 'linear-gradient(135deg, #102B2B, #63C7A5)' },
  { key: 'sage', label: 'Sage · 鼠尾草绿', swatch: '#789B79' },
  { key: 'ivory', label: 'Ivory · 象牙白', swatch: '#B8AD91' },
  { key: 'lavender', label: 'Lavender Mist · 薰衣草灰', swatch: '#A99BCF' },
  { key: 'glacier', label: 'Glacier · 冰川蓝', swatch: '#79B7E8' },
  { key: 'mint', label: 'Mint Green · 薄荷奶绿', swatch: '#55C99A' },
]

const STORAGE_KEY = 'saas_theme'

function isValid(value: unknown): value is ThemeKey {
  return typeof value === 'string' && themeOptions.some((item) => item.key === value)
}

function readInitial(): ThemeKey {
  if (typeof window === 'undefined') return 'aurora'
  try {
    const stored = window.localStorage.getItem(STORAGE_KEY)
    if (isValid(stored)) return stored
  } catch {
    // 隐私模式或存储不可用时静默回退
  }
  return 'aurora'
}

const current = ref<ThemeKey>(readInitial())

function apply(key: ThemeKey) {
  if (!isValid(key)) return
  current.value = key
  if (typeof document !== 'undefined') document.documentElement.dataset.theme = key
  try {
    window.localStorage.setItem(STORAGE_KEY, key)
  } catch {
    // 存储失败不影响当前会话
  }
}

/** 全局单例主题状态：设置 data-theme 并持久化，组件间共享 */
export function useTheme() {
  return {
    theme: current,
    themes: themeOptions,
    setTheme: apply,
    init: () => apply(current.value),
  }
}
