import { ElMessage } from 'element-plus'

export type ToastKind = 'info' | 'success' | 'warning' | 'error'

/** 全局反馈中心：统一走 Element Plus 的 ElMessage */
export function useToast() {
  function show(message: string, kind: ToastKind = 'info') {
    if (kind === 'success') ElMessage.success(message)
    else if (kind === 'warning') ElMessage.warning(message)
    else if (kind === 'error') ElMessage.error(message)
    else ElMessage.info(message)
  }

  return {
    show,
    info: (message: string) => show(message, 'info'),
    success: (message: string) => show(message, 'success'),
    warning: (message: string) => show(message, 'warning'),
    error: (message: string) => show(message, 'error'),
  }
}
