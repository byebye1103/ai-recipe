<script setup lang="ts">
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowRight } from '@element-plus/icons-vue'
import { iconOf } from '@/config/icons'
import { menuAbsolutePath } from '@/utils/menu-path'
import type { MenuNode } from '@/stores/menu'

defineOptions({ name: 'SidebarNav' })

const props = withDefaults(defineProps<{
  nodes: MenuNode[]
  collapsed?: boolean
  depth?: number
  parentPath?: string
}>(), {
  collapsed: false,
  depth: 0,
  parentPath: '',
})

const route = useRoute()
const opened = ref<Record<string, boolean>>({})

/** 默认折叠；仅当激活路由位于该父级之下时自动展开 */
function isOpen(node: MenuNode) {
  return opened.value[node.id] ?? containsActive(node)
}

function toggle(node: MenuNode) {
  opened.value[node.id] = !isOpen(node)
}

function containsActive(node: MenuNode) {
  const path = pathOf(node)
  return route.path === path || route.path.startsWith(`${path}/`)
}

function pathOf(node: MenuNode) {
  return menuAbsolutePath(node, props.parentPath)
}

/** 折叠态没有展开分组，父节点需落到自身页面或其第一个子页面 */
function linkOf(node: MenuNode) {
  if (node.component) return pathOf(node)
  const first = node.children?.[0]
  return first ? menuAbsolutePath(first, pathOf(node)) : pathOf(node)
}

function isActive(node: MenuNode) {
  const path = pathOf(node)
  return route.path === path || route.path.startsWith(`${path}/`)
}

/** 目录节点仅当路由精确落在自身时才高亮，避免祖先目录因路径前缀一起亮起 */
function isBranchActive(node: MenuNode) {
  return !!node.component && route.path === pathOf(node)
}

function indentStyle() {
  if (props.collapsed || props.depth === 0) return {}
  return { paddingLeft: `${8 + props.depth * 14}px` }
}
</script>

<template>
  <div>
    <template v-for="node in props.nodes" :key="node.id">
      <template v-if="node.children?.length && !props.collapsed">
        <button
          type="button"
          class="nav-item"
          :class="{ 'is-active': isBranchActive(node) }"
          :style="indentStyle()"
          :title="node.name"
          @click="toggle(node)"
        >
          <el-icon class="nav-item__glyph"><component :is="iconOf(node.icon)" /></el-icon>
          <span class="nav-item__label">{{ node.name }}</span>
          <el-icon class="nav-item__arrow" :class="{ 'is-open': isOpen(node) }"><ArrowRight /></el-icon>
        </button>
        <SidebarNav
          v-if="isOpen(node)"
          :nodes="node.children"
          :collapsed="props.collapsed"
          :depth="props.depth + 1"
          :parent-path="pathOf(node)"
        />
      </template>

      <router-link
        v-else
        :to="linkOf(node)"
        class="nav-item"
        :class="{ 'is-active': isActive(node) }"
        :style="indentStyle()"
        :title="node.name"
      >
        <el-icon class="nav-item__glyph"><component :is="iconOf(node.icon)" /></el-icon>
        <span v-if="!props.collapsed" class="nav-item__label">{{ node.name }}</span>
      </router-link>
    </template>
  </div>
</template>
