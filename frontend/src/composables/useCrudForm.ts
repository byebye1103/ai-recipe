import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { create, detail, update } from '@/api/modules'
import type { Row } from '@/types/api'
import { useToast } from '@/composables/useToast'

/**
 * 独立表单页共享流程：按路由 id 加载详情、校验、清洗载荷、新建/更新提交。
 * 与 useCrudPage 的区别：状态在页面内而非弹窗内，支持深链刷新与返回。
 */
export interface CrudFormOptions<T extends object> {
  /** 后端标准 CRUD 路径，如 /user */
  path: string
  /** 新建表单初值工厂 */
  defaultForm: () => T
  /** 详情加载后的准备钩子，如加载关联明细 */
  prepareDetail?: (data: T) => T | Promise<T>
  /** 仅新建提交的字段，编辑时剔除 */
  createOnly?: string[]
  /** 提交时始终剔除的字段 */
  updateHidden?: string[]
  /** 提交前把 JSON 字符串解析为对象的字段 */
  jsonFields?: string[]
  /** 提交前补齐秒数的 datetime-local 字段 */
  datetimeFields?: string[]
  /** 提交前最终转换载荷 */
  transformPayload?: (payload: Row, editing: boolean) => Row | Promise<Row>
  /** 页面自定义校验，返回以字段名为键的错误表 */
  validate?: (form: T, editing: boolean) => Record<string, string>
  /** 保存成功提示 */
  successMessage?: (editing: boolean) => string
  /** 保存成功后跳转路径；默认返回上一页 */
  backPath?: string
}

export function useCrudForm<T extends object = Row>(options: CrudFormOptions<T>) {
  const route = useRoute()
  const router = useRouter()
  const toast = useToast()

  const id = computed(() => {
    const value = route.params.id
    return value === undefined || value === '' ? null : String(value)
  })
  const editing = computed(() => id.value !== null)

  const form = ref<T>(structuredClone(options.defaultForm()) as T)
  const errors = ref<Record<string, string>>({})
  const loading = ref(false)
  const submitting = ref(false)
  /** true 表示只读查看页，不加载编辑态也不可提交 */
  const readonly = computed(() => route.meta.readonly === true)

  async function load() {
    if (!id.value) {
      form.value = structuredClone(options.defaultForm()) as T
      return
    }
    loading.value = true
    try {
      const data = await detail(options.path, id.value)
      form.value = (options.prepareDetail
        ? await options.prepareDetail(data as T)
        : (data as T)) ?? (structuredClone(options.defaultForm()) as T)
    } finally {
      loading.value = false
    }
  }

  function buildPayload(): Row {
    const payload: Row = { ...(form.value as Row) }
    if (editing.value) {
      for (const key of options.createOnly ?? []) delete payload[key]
      for (const key of options.updateHidden ?? []) delete payload[key]
    }
    for (const key of Object.keys(payload)) {
      const value = payload[key]
      if (value === '' || value === undefined) {
        delete payload[key]
        continue
      }
      if (options.jsonFields?.includes(key) && typeof value === 'string') {
        payload[key] = JSON.parse(value)
      }
      if (options.datetimeFields?.includes(key) && typeof value === 'string' && value.length === 16) {
        payload[key] = `${value}:00`
      }
    }
    return payload
  }

  async function back() {
    if (options.backPath) {
      await router.push(options.backPath)
      return
    }
    if (window.history.length > 1) router.back()
    else await router.push('/')
  }

  async function submit() {
    if (readonly.value) return
    const nextErrors = options.validate ? options.validate(form.value, editing.value) : {}
    errors.value = nextErrors
    if (Object.keys(nextErrors).length) return

    submitting.value = true
    try {
      let payload = buildPayload()
      if (options.transformPayload) {
        payload = await options.transformPayload(payload, editing.value)
      }
      if (editing.value && id.value !== null) {
        await update(options.path, id.value, payload)
      } else {
        await create(options.path, payload)
      }
      toast.success(options.successMessage?.(editing.value) ?? (editing.value ? '已保存修改' : '已创建记录'))
      await back()
    } catch (error) {
      const failure = error as Error & { code?: number }
      if (failure.code === undefined && failure.message) toast.error(failure.message)
    } finally {
      submitting.value = false
    }
  }

  onMounted(load)

  return {
    id,
    editing,
    readonly,
    form,
    errors,
    loading,
    submitting,
    load,
    submit,
    back,
  }
}
