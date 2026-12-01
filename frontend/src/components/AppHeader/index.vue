<script setup lang="ts">
/**
 * 全局顶栏：面包屑/页面上下文 + 搜索/通知/用户功能。
 * 只承载全局操作，不放业务导航，避免与 Sidebar 重复。
 */
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, Bell, Brush, Check, Menu as MenuIcon, Search } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useMenuStore } from '@/stores/menu'
import { useNotificationStore } from '@/stores/notification'
import { useToast } from '@/composables/useToast'
import { useTheme, type ThemeKey } from '@/composables/useTheme'
import { flattenMenuNodes } from '@/utils/menu-path'

defineOptions({ name: 'AppHeader' })

const emit = defineEmits<{ 'toggle-nav': []; logout: [] }>()

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const menuStore = useMenuStore()
const notificationStore = useNotificationStore()
const toast = useToast()
const { theme, themes, setTheme } = useTheme()

const currentTitle = computed(() => String(route.meta.title ?? '管理控制台'))

/** 按层级菜单拼出面包屑；表单页等无菜单路径由已有层级推断 */
const breadcrumb = computed(() => {
  const flat = flattenMenuNodes(menuStore.visibleTree)
  const hit = flat.find((item) => item.path === route.path || route.path.startsWith(`${item.path}/`))
  if (!hit) return [currentTitle.value]
  const names: string[] = []
  let prefix = ''
  for (const segment of hit.path.split('/').filter(Boolean)) {
    prefix += `/${segment}`
    const match = flat.find((item) => item.path === prefix)
    if (match) names.push(match.node.name)
  }
  // 表单页不在导航树里，命中父级路径时把当前页标题补上
  if (!flat.some((item) => item.path === route.path)) names.push(currentTitle.value)
  return names.length ? names : [currentTitle.value]
})

/** 全局功能搜索：从动态菜单派生，不额外维护一套映射 */
const searchEntries = computed(() =>
  flattenMenuNodes(menuStore.visibleTree)
    .filter((item) => Boolean(item.node.component))
    .map((item) => ({ path: item.path, label: item.node.name, parent: item.path.split('/').slice(0, -1).join('/') })),
)
const searchTarget = ref('')

function onSearch(path: string) {
  if (!path) return
  void router.push(path)
  searchTarget.value = ''
}

interface Notice {
  id: number | string
  title: string
  description: string
  time: string
  readFlag: number
}

const notices = computed<Notice[]>(() =>
  notificationStore.recent.map((item) => ({
    id: item.id,
    title: item.title,
    description: item.content ?? '',
    time: item.gmtCreate ?? '',
    readFlag: item.readFlag,
  })),
)

function clearNotices() {
  void notificationStore.markAll()
}

function openCenter() {
  void router.push('/notification')
}

function onThemeCommand(key: ThemeKey) {
  setTheme(key)
}

const initial = computed(() => (auth.userName === '未登录' ? '?' : auth.userName.slice(0, 1).toUpperCase()))
const roleLabel = computed(() =>
  auth.isPlatformAdmin ? '平台管理员' : auth.tenantName || '系统用户')

async function onUserCommand(command: string) {
  if (command === 'copy') {
    try {
      await navigator.clipboard.writeText(auth.userName)
      toast.success('已复制用户名')
    } catch {
      toast.warning('复制失败，请手动复制')
    }
    return
  }
  if (command === 'logout') emit('logout')
}
</script>

<template>
  <header class="app-header">
    <div class="app-header__context">
      <el-button class="app-header__mobilebar" link aria-label="打开导航" @click="emit('toggle-nav')">
        <el-icon><MenuIcon /></el-icon>
      </el-button>
      <span class="eyebrow app-header__eyebrow">WORKSPACE</span>
      <el-breadcrumb separator="/" class="app-header__crumbs">
        <el-breadcrumb-item v-for="(crumb, index) in breadcrumb" :key="`${crumb}-${index}`">
          {{ crumb }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="app-header__tools">
      <el-select
        v-model="searchTarget"
        class="app-header__search"
        filterable
        clearable
        placeholder="搜索功能"
        aria-label="搜索功能"
        @change="onSearch"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
        <el-option
          v-for="item in searchEntries"
          :key="item.path"
          :label="item.label"
          :value="item.path"
        >
          <span class="app-header__option">
            <span>{{ item.label }}</span>
            <span class="app-header__option-path">{{ item.path }}</span>
          </span>
        </el-option>
      </el-select>

      <el-popover placement="bottom-end" :width="320" trigger="click" popper-class="app-header__notice-popper">
        <template #reference>
          <el-button class="app-header__icon" link aria-label="通知中心">
            <el-badge :value="notificationStore.unread" :hidden="!notificationStore.unread" :max="9">
              <el-icon><Bell /></el-icon>
            </el-badge>
          </el-button>
        </template>
        <div class="notice-center">
          <div class="notice-center__head">
            <strong>通知中心</strong>
            <el-button v-if="notices.length" link type="primary" @click="clearNotices">全部已读</el-button>
          </div>
          <div v-if="!notices.length" class="notice-center__empty">暂无新通知</div>
          <div v-for="notice in notices" :key="notice.id" class="notice-center__item">
            <div class="notice-center__title">{{ notice.title }}</div>
            <p>{{ notice.description }}</p>
            <span class="notice-center__time">{{ notice.time }}</span>
          </div>
          <div class="notice-center__more">
            <el-button link type="primary" @click="openCenter">查看全部</el-button>
          </div>
        </div>
      </el-popover>

      <el-dropdown trigger="click" @command="onThemeCommand">
        <el-button class="app-header__icon" link aria-label="切换主题">
          <el-icon><Brush /></el-icon>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item v-for="item in themes" :key="item.key" :command="item.key">
              <span class="theme-option">
                <span class="theme-option__swatch" :style="{ background: item.swatch }" />
                <span>{{ item.label }}</span>
                <el-icon v-if="theme === item.key" class="theme-option__check"><Check /></el-icon>
              </span>
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>

      <span class="app-header__divider" aria-hidden="true" />

      <el-dropdown trigger="click" @command="onUserCommand">
        <button class="app-header__user" type="button">
          <span class="app-header__avatar">{{ initial }}</span>
          <span class="app-header__user-meta">
            <strong>{{ auth.userName }}</strong>
            <small>{{ roleLabel }}</small>
          </span>
          <el-icon><ArrowDown /></el-icon>
        </button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="copy">复制用户名</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>
