import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import request from '@/api/request'
import type { ApiResult } from '@/types/api'

export interface MenuItemDto {
  id: string
  parentId: string | null
  name: string
  path: string
  icon: string
  component: string
  /** 菜单类型：M目录 C页面 F按钮 */
  menuType?: string
  /** 权限标识，如 system:user:remove */
  perms?: string | null
  /** 路由元信息 JSON 字符串，如 {"readonly":true} */
  routeMeta: string
  sortNo: number
  visible: number
  status: number
}

export interface MenuNode extends MenuItemDto {
  children: MenuNode[]
}

/** 平铺菜单 -> 父子树（parentId 为空或 '0' 视为顶级） */
export function buildMenuTree(list: MenuItemDto[]): MenuNode[] {
  const map = new Map<string, MenuNode>()
  for (const item of list) {
    map.set(String(item.id), { ...item, children: [] })
  }
  const roots: MenuNode[] = []
  for (const item of list) {
    const node = map.get(String(item.id))!
    const parent = item.parentId ? map.get(String(item.parentId)) : undefined
    if (parent && parent !== node) {
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  }
  const sort = (nodes: MenuNode[]) => {
    nodes.sort((a, b) => a.sortNo - b.sortNo || String(a.id).localeCompare(String(b.id)))
    nodes.forEach((node) => sort(node.children))
  }
  sort(roots)
  return roots
}

/** 剔除隐藏项；隐藏父级下的可见子级会被提升到上一层，避免导航丢失 */
function pruneHidden(nodes: MenuNode[]): MenuNode[] {
  const result: MenuNode[] = []
  for (const node of nodes) {
    const children = pruneHidden(node.children)
    if (node.visible === 1) result.push({ ...node, children })
    else result.push(...children)
  }
  return result
}

export const useMenuStore = defineStore('menu', () => {
  /** 全部启用菜单：可见项 + 隐藏项（隐藏项用于注册新增/编辑/详情路由） */
  const items = ref<MenuItemDto[]>([])
  const loaded = ref(false)
  const tree = computed(() => buildMenuTree(items.value))
  const visibleItems = computed(() => items.value.filter((item) => item.visible === 1))
  const visibleTree = computed(() => pruneHidden(tree.value))

  async function fetchNav() {
    try {
      const response = await request.get<ApiResult<MenuItemDto[]>>('/menu/nav')
      items.value = (response.data.data ?? []).map((item) => ({
        ...item,
        routeMeta: item.routeMeta ?? '',
      }))
    } catch {
      items.value = []
    }
    loaded.value = true
  }

  function reset() {
    items.value = []
    loaded.value = false
  }

  return { items, tree, visibleItems, visibleTree, loaded, fetchNav, reset }
})
