import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import Layout from '@/layout/index.vue'
import RouterHost from '@/components/RouterHost/index.vue'
import { menuSegment } from '@/utils/menu-path'
import type { MenuItemDto } from '@/stores/menu'

/**
 * 页面组件自动发现：只有 views/页面名/index.vue 会被识别为页面。
 * 页面私有模块可以放在同级目录；菜单 component 填写相对 src 的 index.vue 路径。
 */
const pageLoaders = import.meta.glob('../views/**/index.vue')

function loaderKey(component: string): string | null {
  const normalized = String(component ?? '').replace(/^\/+/, '')
  if (!normalized) return null
  const rel = normalized.startsWith('src/') ? normalized.slice(4) : normalized
  const key = `../${rel}`
  return Object.prototype.hasOwnProperty.call(pageLoaders, key) ? key : null
}

interface MenuNode extends MenuItemDto {
  children: MenuNode[]
}

/** 平铺菜单 -> 树；循环引用或自引用节点按根节点处理 */
function buildTree(items: MenuItemDto[]): MenuNode[] {
  const map = new Map<string, MenuNode>()
  for (const item of items) map.set(String(item.id), { ...item, children: [] })
  const roots: MenuNode[] = []
  for (const item of items) {
    const node = map.get(String(item.id))!
    const parent = item.parentId ? map.get(String(item.parentId)) : undefined
    if (parent && parent !== node) parent.children.push(node)
    else roots.push(node)
  }
  const sort = (nodes: MenuNode[]) => {
    nodes.sort((a, b) => a.sortNo - b.sortNo || String(a.id).localeCompare(String(b.id)))
    nodes.forEach((node) => sort(node.children))
  }
  sort(roots)
  return roots
}

const segmentOf = menuSegment

/**
 * 递归生成路由：有子菜单的节点成为父路由，子路由路径按目录层级相对拼接。
 * 父节点没有对应页面时用 RouterHost 承载 <router-view />；
 * 父节点有页面时，由该页面自行决定在哪里放置 <router-view />。
 */
function routeOf(node: MenuNode, parentPath = ''): RouteRecordRaw | null {
  const segment = segmentOf(node.path)
  if (!segment) return null

  const absolute = parentPath ? `${parentPath}/${segment}` : `/${segment}`
  const children = node.children
    .map((child) => routeOf(child, absolute))
    .filter((route): route is RouteRecordRaw => Boolean(route))
  const key = loaderKey(node.component)

  if (!key && !children.length) return null

  const route = {
    path: parentPath ? segment : absolute,
    name: `dyn-${node.id}`,
    component: key ? pageLoaders[key] : RouterHost,
    meta: { title: node.name, icon: node.icon },
  } as RouteRecordRaw & { children?: RouteRecordRaw[]; redirect?: string }

  if (children.length) {
    route.children = children
    route.redirect = `${absolute}/${segmentOf(children[0].path)}`
  }

  return route
}

const DYNAMIC_PREFIX = 'dyn-'
const HIDDEN_PREFIX = 'hidden-'
let dynamicReady = false
let ensuring: Promise<void> | null = null

/** 菜单加载后的首页路径：取第一个已注册的叶子路由 */
export function firstMenuPath(): string {
  const candidates = router.getRoutes().filter((route) => String(route.name ?? '').startsWith(DYNAMIC_PREFIX))
  const first = candidates.find((route) => !route.children?.length) ?? candidates[0]
  if (!first?.path) return ''
  const path = String(first.path)
  return path.startsWith('/') ? path : `/${path}`
}

/** 拉取菜单并按 component 路径动态注册路由；force=true 用于菜单变更后刷新 */
export async function ensureMenus(force = false): Promise<void> {
  if (dynamicReady && !force) return
  if (ensuring && !force) return ensuring

  ensuring = (async () => {
    const { useMenuStore } = await import('@/stores/menu')
    const store = useMenuStore()
    await store.fetchNav()

    for (const route of router.getRoutes()) {
      const name = String(route.name ?? '')
      if (name.startsWith(DYNAMIC_PREFIX) || name.startsWith(HIDDEN_PREFIX)) router.removeRoute(name)
    }
    dynamicReady = false

    // 隐藏项不参与动态菜单树，否则会改变父菜单 redirect 与首页推断；
    // 它们由下面的 hiddenRoutes 独立注册为 layout 下的平级路由。
    for (const node of buildTree(store.items.filter((item) => item.visible === 1))) {
      const route = routeOf(node)
      if (route) router.addRoute('layout', route)
    }
    for (const route of hiddenRoutes(store.items)) router.addRoute('layout', route)
    dynamicReady = true
  })()

  try {
    await ensuring
  } finally {
    ensuring = null
  }
}

/** 解析菜单下发的 route_meta；只接受对象，解析失败时按空元信息处理 */
function metaOf(raw: unknown): Record<string, unknown> {
  if (!raw) return {}
  try {
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed)
      ? (parsed as Record<string, unknown>)
      : {}
  } catch {
    return {}
  }
}

/** 按 parentId 链拼完整路径，隐藏父级也参与拼接 */
function absolutePathOf(item: MenuItemDto, byId: Map<string, MenuItemDto>): string {
  const chain: MenuItemDto[] = []
  const seen = new Set<string>()
  let current: MenuItemDto | undefined = item
  while (current && !seen.has(String(current.id))) {
    seen.add(String(current.id))
    chain.unshift(current)
    const parentId: string = current.parentId ? String(current.parentId) : ''
    current = parentId ? byId.get(parentId) : undefined
  }
  return `/${chain.map((node) => menuSegment(node.path)).filter(Boolean).join('/')}`
}

/**
 * 隐藏菜单即表单页路由（新增/编辑/详情），由后端下发，前端不再硬编码。
 * 与列表页同级注册在 layout 下，避免依赖列表页组件内部的 router-view。
 */
function hiddenRoutes(items: MenuItemDto[]): RouteRecordRaw[] {
  const byId = new Map(items.map((item) => [String(item.id), item]))
  return items
    .filter((item) => item.visible === 0)
    .flatMap((item) => {
      const key = loaderKey(item.component)
      if (!key) return []
      return [{
        path: absolutePathOf(item, byId),
        name: `${HIDDEN_PREFIX}${item.id}`,
        component: pageLoaders[key],
        meta: { title: item.name, hidden: true, ...metaOf(item.routeMeta) },
      } as RouteRecordRaw]
    })
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      component: pageLoaders['../views/Login/index.vue'],
      meta: { title: '登录' },
    },
    {
      path: '/',
      name: 'layout',
      component: Layout,
      redirect: () => firstMenuPath() || '/login',
      children: [],
    },
    {
      // 未知路径统一回首页
      path: '/:pathMatch(.*)*',
      redirect: () => firstMenuPath() || '/login',
    },
  ],
})

router.beforeEach(async (to) => {
  const token = localStorage.getItem('saas_token')
  if (to.path !== '/login' && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  // 热更新、菜单保存或直接刷新后动态路由可能缺失，导航时补齐，避免点击菜单无反应
  if (token && !dynamicReady) await ensureMenus()
  if (to.path === '/login' && token) {
    const home = firstMenuPath()
    return home ? { path: home } : true
  }
  return true
})

export default router
