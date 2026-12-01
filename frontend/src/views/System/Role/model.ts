export type Value = string | number | null | undefined

export interface RoleRow {
  id?: string | number
  tenantId?: Value
  roleName?: Value
  roleCode?: Value
  sortNo?: Value
  status?: Value
  remark?: Value
  menuIds?: string[]
  userCount?: number
  gmtCreate?: Value
  gmtModified?: Value
}

/** 菜单授权树节点：由扁平菜单列表拼装 */
export interface MenuTreeNode {
  id: string
  label: string
  children: MenuTreeNode[]
}
