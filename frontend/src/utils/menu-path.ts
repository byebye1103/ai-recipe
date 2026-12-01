/**
 * 菜单路径统一计算：菜单表里存的是相对段（如 dict），
 * 注册成路由后是层级路径（如 /system/dict）。
 * 侧边栏、首页快捷入口、当前选中态都必须走这里，避免拼出 /dict 这种不存在的路径。
 */
export interface PathNode {
  path: string
  children?: PathNode[]
}

/** 去掉首尾斜杠与空白，兼容数据库中误存的前导空格 */
export function menuSegment(path: unknown): string {
  return String(path ?? '').replace(/\s+/g, '').replace(/^\/+|\/+$/g, '')
}

export function menuAbsolutePath(node: PathNode, parentPath = ''): string {
  const segment = menuSegment(node.path)
  if (!segment) return parentPath || '/'
  return parentPath ? `${parentPath}/${segment}` : `/${segment}`
}

/** 展平菜单树，保留每个节点的完整路由路径 */
export function flattenMenuNodes<T extends PathNode>(
  nodes: T[],
  parentPath = '',
): Array<{ node: T; path: string }> {
  const result: Array<{ node: T; path: string }> = []
  for (const node of nodes) {
    const path = menuAbsolutePath(node, parentPath)
    result.push({ node, path })
    if (node.children?.length) result.push(...flattenMenuNodes(node.children as T[], path))
  }
  return result
}
