export type Value = string | number | null | undefined

export interface UserRow {
  id?: string | number
  tenantId?: Value
  tenantName?: Value
  username?: Value
  password?: Value
  nickname?: Value
  avatarUrl?: string | null
  email?: Value
  phone?: Value
  status?: Value
  roleIds?: string[]
  roleNames?: string[]
  lastLoginTime?: Value
  gmtCreate?: Value
}
