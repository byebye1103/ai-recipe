export type Value = string | number | null | undefined

export interface TenantRow {
  id?: string | number
  tenantName?: Value
  tenantCode?: Value
  contactPerson?: Value
  contactPhone?: Value
  inviteCode?: Value
  status?: Value
  remark?: Value
  gmtCreate?: Value
  gmtModified?: Value
}
