<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/api/request'
import PageShell from '@/components/PageShell/index.vue'
import { ensureMenus } from '@/router'
import { buildMenuTree } from '@/stores/menu'
import type { MenuItemDto, MenuNode } from '@/stores/menu'
import { iconOf } from '@/config/icons'
import { useConfirm } from '@/composables/useConfirm'
import { useToast } from '@/composables/useToast'
import { useDictOptions } from '@/composables/useDictOptions'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const confirm = useConfirm()
const toast = useToast()
const dict = useDictOptions(['MENU_VISIBLE', 'COMMON_STATUS'])
const auth = useAuthStore()

/** 显示切换是编辑操作，权限与后端 system:menu:edit 护栏一致 */
const canManage = computed(() => auth.can('system:menu:edit'))

const rows = ref<MenuItemDto[]>([])
const loading = ref(false)
const expandAll = ref(false)
const tableRef = ref()

const treeRows = computed(() => buildMenuTree(rows.value))

function menuType(row: MenuNode) {
  if (row.menuType === 'F') return '按钮'
  return row.children?.length ? '目录' : '菜单'
}

/** 展开全部 / 折叠全部：default-expand-all 只在首次渲染生效，需逐行控制 */
function flattenNodes(nodes: MenuNode[]): MenuNode[] {
  return nodes.flatMap((node) =>
    node.children?.length ? [node, ...flattenNodes(node.children)] : [node])
}

function toggleExpandAll() {
  expandAll.value = !expandAll.value
  void nextTick(() => {
    for (const node of flattenNodes(treeRows.value)) {
      if (node.children?.length) tableRef.value?.toggleRowExpansion(node, expandAll.value)
    }
  })
}

async function load() {
  loading.value = true
  try {
    const response = await request.get<{ data: MenuItemDto[] }>('/menu/list')
    rows.value = response.data.data ?? []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  void router.push('/system/menu/new')
}

function openEdit(row: MenuItemDto) {
  void router.push(`/system/menu/${row.id}/edit`)
}

async function removeRow(row: MenuItemDto) {
  const ok = await confirm.confirm({
    title: '删除菜单',
    message: `确认删除菜单「${row.name}」？其下级菜单将变为顶级。`,
    confirmText: '删除',
    danger: true,
  })
  if (!ok) return
  await request.delete(`/menu/${row.id}`)
  toast.success('菜单已删除')
  await ensureMenus(true)
  await load()
}

async function toggleVisible(row: MenuNode) {
  await request.put(`/menu/${row.id}`, { ...row, visible: row.visible === 1 ? 0 : 1 })
  await ensureMenus(true)
  await load()
}

onMounted(load)
</script>

<template>
  <PageShell title="菜单管理">
    <template #actions>
      <el-button @click="toggleExpandAll">{{ expandAll ? '折叠全部' : '展开全部' }}</el-button>
      <el-button v-permission="'system:menu:create'" type="primary" @click="openCreate">＋ 新增菜单</el-button>
    </template>

    <el-table
      ref="tableRef"
      :data="treeRows"
      v-loading="loading"
      row-key="id"
      :tree-props="{ children: 'children' }"
      :default-expand-all="expandAll"
      style="width: 100%"
    >
      <el-table-column prop="name" label="菜单名称" min-width="180">
        <template #default="{ row }">
          <el-icon class="menu-tree__glyph"><component :is="iconOf(row.icon)" /></el-icon>
          <span>{{ row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="menuType(row) === '目录' ? 'warning' : menuType(row) === '按钮' ? 'info' : 'primary'"
                  size="small">{{ menuType(row) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="perms" label="权限标识" min-width="150">
        <template #default="{ row }">{{ row.perms || '—' }}</template>
      </el-table-column>
      <el-table-column prop="sortNo" label="排序" width="70" />
      <el-table-column prop="path" label="路由地址" min-width="140">
        <template #default="{ row }">/{{ row.path }}</template>
      </el-table-column>
      <el-table-column prop="component" label="组件路径" min-width="220">
        <template #default="{ row }">{{ row.component || '—' }}</template>
      </el-table-column>
      <el-table-column label="显示" width="80">
        <template #default="{ row }">
          <el-button v-if="canManage" link @click="toggleVisible(row)">
            <el-tag :type="dict.tagOf('MENU_VISIBLE', row.visible)" size="small">
              {{ dict.labelOf('MENU_VISIBLE', row.visible) }}
            </el-tag>
          </el-button>
          <el-tag v-else :type="dict.tagOf('MENU_VISIBLE', row.visible)" size="small">
            {{ dict.labelOf('MENU_VISIBLE', row.visible) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
            {{ dict.labelOf('COMMON_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/system/menu/${row.id}/view`)">查看</el-button>
          <el-button v-permission="'system:menu:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-permission="'system:menu:remove'" link type="danger" @click="removeRow(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无菜单" :image-size="60" /></template>
    </el-table>
  </PageShell>
</template>
