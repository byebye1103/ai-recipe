<script setup lang="ts">
// 菜单 新增 / 编辑页：从 /menu/list 按路由 id 定位记录，保存后刷新动态路由
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/api/request'
import type { ApiResult } from '@/types/api'
import { ensureMenus } from '@/router'
import { buildMenuTree, type MenuItemDto, type MenuNode } from '@/stores/menu'
import { iconNames } from '@/config/icons'
import { useToast } from '@/composables/useToast'
import { useDictOptions } from '@/composables/useDictOptions'
import MenuForm from '../components/MenuForm.vue'
import type { SelectOption } from '../model'

type MenuFormData = Omit<MenuItemDto, 'id'>

defineOptions({ name: 'MenuFormPage' })

const route = useRoute()
const router = useRouter()
const toast = useToast()
const dict = useDictOptions(['MENU_VISIBLE', 'COMMON_STATUS'])

const id = computed(() => {
  const value = route.params.id
  return value ? String(value) : null
})
const editing = computed(() => id.value !== null)
const readonly = computed(() => route.meta.readonly === true)
const loading = ref(false)
const submitting = ref(false)

const form = reactive<MenuFormData>({
  parentId: null,
  name: '',
  path: '',
  icon: 'Document',
  component: 'views/Dashboard/index.vue',
  menuType: 'C',
  perms: '',
  routeMeta: '',
  sortNo: 0,
  visible: 1,
  status: 1,
})

const allMenus = ref<MenuItemDto[]>([])

// 按目录层级扫描所有页面；菜单 component 填相对 src 的完整路径
const pageModules = import.meta.glob('../../../views/**/index.vue')
const componentOptions = Object.keys(pageModules)
  .map((key) => key.replace(/^\.\.\/\.\.\/\.\.\/views\//, '').replace(/\/index\.vue$/, ''))
  .filter((name) => name !== 'Login')
  .sort()
  .map((name) => ({ value: `views/${name}/index.vue`, label: name })) as SelectOption[]

const treeRows = computed(() => buildMenuTree(allMenus.value))

const parentTree = computed(() => {
  if (!id.value) return treeRows.value
  const strip = (nodes: MenuNode[]): MenuNode[] =>
    nodes.filter((node) => node.id !== id.value)
      .map((node) => ({ ...node, children: strip(node.children) }))
  return strip(treeRows.value)
})

const parentOptions = computed<SelectOption[]>(() => {
  const result: SelectOption[] = []
  const walk = (nodes: MenuNode[], depth: number) => {
    for (const node of nodes) {
      result.push({ value: node.id, label: `${'— '.repeat(depth)}${node.name}` })
      walk(node.children, depth + 1)
    }
  }
  walk(parentTree.value, 0)
  return result
})

async function load() {
  loading.value = true
  try {
    const response = await request.get<ApiResult<MenuItemDto[]>>('/menu/list')
    allMenus.value = response.data.data ?? []
    const current = id.value ? allMenus.value.find((item) => item.id === id.value) : undefined
    if (current) {
      Object.assign(form, {
        parentId: current.parentId || null,
        name: current.name,
        path: current.path,
        icon: current.icon,
        component: current.component,
        menuType: current.menuType || 'C',
        perms: current.perms || '',
        routeMeta: current.routeMeta || '',
        sortNo: current.sortNo,
        visible: current.visible,
        status: current.status,
      })
    } else if (!id.value) {
      Object.assign(form, {
        parentId: null,
        name: '',
        path: '',
        icon: 'Document',
        component: 'views/Dashboard/index.vue',
        menuType: 'C',
        perms: '',
        routeMeta: '',
        sortNo: allMenus.value.length * 10 + 10,
        visible: 1,
        status: 1,
      })
    }
  } finally {
    loading.value = false
  }
}

async function back() {
  await router.push('/system/menu')
}

async function submit() {
  if (readonly.value) return
  if (!form.name?.trim() || !form.path?.trim()) {
    toast.warning('菜单名称与路由地址不能为空')
    return
  }
  if (form.routeMeta?.trim()) {
    try {
      JSON.parse(form.routeMeta)
    } catch {
      toast.warning('路由元信息必须是合法 JSON')
      return
    }
  }
  submitting.value = true
  try {
    const payload = { ...form, path: form.path.replace(/^\/+/, '') }
    if (editing.value && id.value) {
      await request.put(`/menu/${id.value}`, payload)
    } else {
      await request.post('/menu', payload)
    }
    toast.success('菜单已保存')
    await ensureMenus(true)
    await back()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <FormPageShell
    :title="readonly ? '菜单详情' : editing ? '编辑菜单' : '新增菜单'"
    :subtitle="editing ? `记录 ID：${id}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <MenuForm
      :form="form"
      :editing="editing"
      :readonly="readonly"
      :parent-options="parentOptions"
      :component-options="componentOptions"
      :icon-names="iconNames"
      :visible-options="dict.optionsOf('MENU_VISIBLE')"
      :status-options="dict.optionsOf('COMMON_STATUS')"
    />
  </FormPageShell>
</template>
