import { ElMessageBox } from 'element-plus'

export interface ConfirmOptions {
  title?: string
  message: string
  confirmText?: string
  cancelText?: string
  danger?: boolean
}

/** 全局确认中心：统一走 Element Plus 的 ElMessageBox */
export function useConfirm() {
  function confirm(options: ConfirmOptions | string): Promise<boolean> {
    const normalized: ConfirmOptions = typeof options === 'string' ? { message: options } : options
    return ElMessageBox.confirm(normalized.message, normalized.title ?? '操作确认', {
      confirmButtonText: normalized.confirmText ?? '确认',
      cancelButtonText: normalized.cancelText ?? '取消',
      type: normalized.danger ? 'warning' : 'info',
      confirmButtonClass: normalized.danger ? 'el-button--danger' : '',
    })
      .then(() => true)
      .catch(() => false)
  }

  return { confirm }
}
