import { onMounted, reactive, ref } from 'vue'
import { dictOptions } from '@/api/modules'
import type { DictOption } from '@/types/api'
import { dictLabel, dictTagType, findDictOption } from '@/utils/dict'

/**
 * 页面级字典加载：每个页面声明自己需要的类型，挂载时请求一次，不做全局缓存。
 * 字典管理页保存后可调用 reload 刷新当前页面选项。
 */
export function useDictOptions<T extends string>(types: T[]) {
  const options = reactive<Record<string, DictOption[]>>({})
  const loading = ref(false)

  async function reload() {
    loading.value = true
    try {
      const result = await dictOptions([...types])
      for (const key of Object.keys(options)) delete options[key]
      Object.assign(options, result)
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    void reload()
  })

  function optionsOf(type: T): DictOption[] {
    return options[type] ?? []
  }

  function labelOf(type: T, value: unknown): string {
    return dictLabel(optionsOf(type), value)
  }

  function tagOf(type: T, value: unknown): string {
    return dictTagType(optionsOf(type), value)
  }

  function optionOf(type: T, value: unknown): DictOption | undefined {
    return findDictOption(optionsOf(type), value)
  }

  return { options, loading, reload, optionsOf, labelOf, tagOf, optionOf }
}
