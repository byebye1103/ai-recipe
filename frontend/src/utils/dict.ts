import type { DictOption } from '@/types/api'

/** 按业务值或字典编码查找选项，统一做字符串比较 */
export function findDictOption(
  options: DictOption[] | undefined,
  value: unknown,
): DictOption | undefined {
  if (value === undefined || value === null || value === '') return undefined
  const target = String(value)
  return options?.find((item) => item.value === target || item.code === target)
}

export function dictLabel(options: DictOption[] | undefined, value: unknown): string {
  return findDictOption(options, value)?.label ?? '—'
}

export function dictTagType(options: DictOption[] | undefined, value: unknown): string {
  return findDictOption(options, value)?.tagType ?? 'info'
}

/** 下拉框绑定值：数值型字典转为 number，保持与后端实体字段类型一致 */
export function dictValue(option: DictOption): string | number {
  const value = option.value
  if (value === '' || Number.isNaN(Number(value))) return value
  return Number(value)
}
