export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

export interface PageParams {
  currentPage: number
  pageSize: number
  [key: string]: string | number | boolean | null | undefined
}

export type Row = Record<string, any>

/** 字典类型：一个字典名下面挂多条 key/value 字典项 */
export interface DictTypeRow {
  id?: string
  dictName?: string
  dictType?: string
  sortNo?: number | string
  status?: number | string
  remark?: string
  /** 字典项数量，由后端统计 */
  itemCount?: number
  gmtCreate?: string
  gmtModified?: string
}

/** 后端字典选项：值与编码均为字符串，展示时按业务字段做字符串比较 */
export interface DictOption {
  code: string
  label: string
  value: string
  tagType?: string | null
  sortNo?: number | null
}
