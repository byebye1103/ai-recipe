export type Value = string | number | null | undefined

export interface DictRow {
  id?: string | number
  dictType?: Value
  dictCode?: Value
  dictLabel?: Value
  dictValue?: Value
  tagType?: Value
  sortNo?: Value
  status?: Value
  gmtCreate?: Value
  gmtModified?: Value
}

/** Element Plus 标签的可选类型，属于展示元数据而非业务字典 */
export const tagTypeOptions = [
  { label: '主色', value: 'primary' },
  { label: '成功', value: 'success' },
  { label: '警告', value: 'warning' },
  { label: '危险', value: 'danger' },
  { label: '信息', value: 'info' },
]
