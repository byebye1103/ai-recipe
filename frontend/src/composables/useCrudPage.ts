import { onMounted, reactive, ref } from 'vue'
import { page, remove } from '@/api/modules'
import type { PageParams, Row } from '@/types/api'
import { useConfirm } from '@/composables/useConfirm'
import { useToast } from '@/composables/useToast'

/**
 * 列表页共享流程：分页、查询、删除。
 * 新增 / 编辑 / 查看已改为独立页面，其表单与提交逻辑在 useCrudForm 中。
 */
export interface CrudOptions<T extends object> {
  /** 后端标准 CRUD 路径，如 /user */
  path: string
  /** 参与查询参数拼装的字段名 */
  searchKeys?: string[]
  /** 固定查询参数，每次请求都会带上（如字典数据页的 dictType） */
  fixedParams?: Record<string, string | number | boolean | null | undefined>
  pageSize?: number
  deleteMessage?: (row: T) => string
}

export interface RequiredField {
  key: string
  label: string
  createOnly?: boolean
}

/** 页面内复用的必填校验，返回以字段名为键的错误表；表单页与 useCrudForm 共用 */
export function validateRequired(
  form: object,
  fields: RequiredField[],
  editing: boolean,
): Record<string, string> {
  const source = form as Row
  const errors: Record<string, string> = {}
  for (const field of fields) {
    if (editing && field.createOnly) continue
    const value = source[field.key]
    if (value === undefined || value === null || value === '') {
      errors[field.key] = `请填写${field.label}`
    }
  }
  return errors
}

export function useCrudPage<T extends object = Row>(options: CrudOptions<T>) {
  const confirm = useConfirm()
  const toast = useToast()

  const rows = ref<T[]>([])
  const total = ref(0)
  const currentPage = ref(1)
  const pageSize = ref(options.pageSize ?? 10)
  const loading = ref(false)
  const search = reactive<Row>({})

  async function load() {
    loading.value = true
    try {
      const params: PageParams = {
        currentPage: currentPage.value,
        pageSize: pageSize.value,
      }
      for (const key of options.searchKeys ?? []) {
        const value = search[key]
        if (value !== undefined && value !== null && value !== '') {
          params[key] = value as string | number
        }
      }
      for (const [key, value] of Object.entries(options.fixedParams ?? {})) {
        if (value !== undefined && value !== null && value !== '') {
          params[key] = value
        }
      }
      const result = await page(options.path, params)
      rows.value = (result.records ?? []) as T[]
      total.value = result.total ?? 0
    } finally {
      loading.value = false
    }
  }

  function applySearch() {
    currentPage.value = 1
    void load()
  }

  function resetSearch() {
    for (const key of options.searchKeys ?? []) search[key] = undefined
    applySearch()
  }

  async function deleteRow(row: T) {
    const id = (row as Row).id
    const ok = await confirm.confirm({
      title: '删除记录',
      message: options.deleteMessage?.(row) ?? `确认删除 ID=${id} 的记录？此操作不可撤销。`,
      confirmText: '删除',
      danger: true,
    })
    if (!ok) return
    await remove(options.path, id)
    toast.success('记录已删除')
    await load()
  }

  function handleSizeChange(size: number) {
    pageSize.value = size
    currentPage.value = 1
    void load()
  }

  function handlePageChange(next: number) {
    currentPage.value = next
    void load()
  }

  onMounted(load)

  return {
    rows,
    total,
    currentPage,
    pageSize,
    loading,
    search,
    load,
    applySearch,
    resetSearch,
    deleteRow,
    handleSizeChange,
    handlePageChange,
  }
}
