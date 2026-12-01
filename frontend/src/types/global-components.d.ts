import type BaseDialog from '@/components/BaseDialog/index.vue'
import type FormPageShell from '@/components/FormPageShell/index.vue'

declare module 'vue' {
  export interface GlobalComponents {
    BaseDialog: typeof BaseDialog
    FormPageShell: typeof FormPageShell
  }
}

export {}
