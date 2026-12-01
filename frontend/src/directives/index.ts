import type { App, Directive } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const focus: Directive<HTMLElement> = {
  mounted(el) {
    queueMicrotask(() => {
      const target = el.matches('input, textarea') ? el : el.querySelector<HTMLElement>('input, textarea')
      target?.focus()
    })
  },
}

const copyHandlers = new WeakMap<HTMLElement, () => void>()

const copy: Directive<HTMLElement, string> = {
  mounted(el, binding) {
    const handler = async () => {
      try {
        await navigator.clipboard.writeText(String(binding.value ?? ''))
        toast.success('已复制')
      } catch {
        toast.warning('复制失败，请手动复制')
      }
    }
    copyHandlers.set(el, handler)
    el.addEventListener('click', handler)
  },
  unmounted(el) {
    const handler = copyHandlers.get(el)
    if (handler) el.removeEventListener('click', handler)
    copyHandlers.delete(el)
  },
}

const permission: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    apply(el, binding.value)
  },
  updated(el, binding) {
    apply(el, binding.value)
  },
}

function apply(el: HTMLElement, value: string | string[]) {
  const auth = useAuthStore()
  const required = Array.isArray(value) ? value : [value]
  // PLATFORM 标识：仅平台管理员；'all' 恒放行；含 ':' 的为权限标识走 perms 匹配；
  // 其余按角色编码匹配（平台管理员与 SUPER_ADMIN 恒放行）
  const allowed = required.includes('PLATFORM')
    ? auth.isPlatformAdmin
    : auth.can(...required.filter(item => item !== 'all'))
      || required.includes('all')
  el.style.display = allowed ? '' : 'none'
}

export function setupDirectives(app: App) {
  app.directive('focus', focus)
  app.directive('copy', copy)
  app.directive('permission', permission)
}
