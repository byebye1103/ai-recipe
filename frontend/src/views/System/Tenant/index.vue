<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { ElTree } from 'element-plus'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import { useToast } from '@/composables/useToast'
import { assignRoleMenus, assignableMenus, rolesByTenant } from '@/api/modules'
import type { MenuTreeNode, RoleRow } from '../Role/model'
import type { TenantRow } from './model'

const router = useRouter()
const toast = useToast()
const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudPage<TenantRow>({
  path: '/tenant',
  searchKeys: ['keyword', 'status'],
})

const {
  rows, total, currentPage, pageSize, loading, search,
  applySearch, resetSearch, deleteRow,
} = crud

function openCreate() {
  void router.push('/system/tenant/new')
}

function openEdit(row: TenantRow) {
  void router.push(`/system/tenant/${row.id}/edit`)
}

// ===== 租户维度角色管理对话框 =====
const roleDialogVisible = ref(false)
const roleDialogTenant = ref<TenantRow | null>(null)
const tenantRoles = ref<RoleRow[]>([])
const roleLoading = ref(false)

async function openRoleDialog(row: TenantRow) {
  roleDialogTenant.value = row
  roleDialogVisible.value = true
  roleLoading.value = true
  try {
    tenantRoles.value = await rolesByTenant(String(row.id))
  } finally {
    roleLoading.value = false
  }
}

// ===== 菜单授权对话框 =====
const menuDialogVisible = ref(false)
const menuDialogRole = ref<RoleRow | null>(null)
const menuTreeData = ref<MenuTreeNode[]>([])
const menuTreeRef = ref<InstanceType<typeof ElTree>>()
const menuSaving = ref(false)
/** 回显时精确模式，避免父节点ID级联勾选全部子节点 */
const menuCheckStrictly = ref(false)

function buildMenuTree(flat: Record<string, unknown>[]): MenuTreeNode[] {
  const nodes = new Map<string, MenuTreeNode>()
  for (const item of flat) {
    nodes.set(String(item.id), { id: String(item.id), label: String(item.name), children: [] })
  }
  const roots: MenuTreeNode[] = []
  for (const item of flat) {
    const node = nodes.get(String(item.id))!
    const parent = item.parentId ? nodes.get(String(item.parentId)) : undefined
    if (parent) parent.children.push(node)
    else roots.push(node)
  }
  return roots
}

async function openMenuDialog(row: RoleRow) {
  menuDialogRole.value = row
  menuDialogVisible.value = true
  const flat = await assignableMenus()
  menuTreeData.value = buildMenuTree(flat)
  await nextTick()
  // 严格模式回显，再恢复级联，避免父节点ID导致全勾
  menuCheckStrictly.value = true
  await nextTick()
  menuTreeRef.value?.setCheckedKeys(row.menuIds ?? [])
  menuCheckStrictly.value = false
}

async function saveMenus() {
  if (!menuDialogRole.value?.id || !menuTreeRef.value) return
  menuSaving.value = true
  try {
    const checked = menuTreeRef.value.getCheckedKeys(false) as string[]
    const halfChecked = menuTreeRef.value.getHalfCheckedKeys() as string[]
    await assignRoleMenus(String(menuDialogRole.value.id), [...checked, ...halfChecked])
    toast.success('菜单授权已保存')
    menuDialogVisible.value = false
    // 刷新该租户角色列表，更新回显
    if (roleDialogTenant.value?.id) {
      tenantRoles.value = await rolesByTenant(String(roleDialogTenant.value.id))
    }
  } finally {
    menuSaving.value = false
  }
}
</script>

<template>
  <PageShell title="租户管理" @search="applySearch">
    <template #actions>
      <el-button v-permission="'system:tenant:create'" type="primary" @click="openCreate">＋ 新建租户</el-button>
    </template>

    <template #filters>
      <el-form-item label="关键词">
        <el-input v-model="search.keyword" placeholder="租户名称/编码" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="search.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="option in dict.optionsOf('COMMON_STATUS')" :key="option.value" :label="option.label"
                     :value="option.value" />
        </el-select>
      </el-form-item>
    </template>

    <template #filter-actions>
      <el-form-item>
        <el-button type="primary" native-type="submit">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <DataTable
      :data="rows"
      :loading="loading"
      :total="total"
      v-model:current="currentPage"
      v-model:page-size="pageSize"
    >
      <el-table-column prop="tenantName" label="租户名称" min-width="160" />
      <el-table-column prop="tenantCode" label="租户编码" width="140" />
      <el-table-column prop="contactPerson" label="联系人" width="120" />
      <el-table-column prop="contactPhone" label="联系电话" width="140" />
      <el-table-column prop="inviteCode" label="邀请码" width="150" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
            {{ dict.labelOf('COMMON_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="gmtCreate" label="创建时间" width="170">
        <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
      </el-table-column>
      <el-table-column label="操作" width="320" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/system/tenant/${row.id}/view`)">查看</el-button>
          <el-button v-permission="'system:tenant:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-permission="'system:role:grant'" link type="primary" @click="openRoleDialog(row)">角色管理</el-button>
          <el-button v-permission="'system:tenant:remove'" link type="danger" @click="deleteRow(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>

    <!-- 租户维度角色管理 -->
    <el-dialog v-model="roleDialogVisible" :title="`角色管理：${roleDialogTenant?.tenantName ?? ''}`" width="760px">
      <el-table :data="tenantRoles" v-loading="roleLoading" row-key="id" size="small">
        <el-table-column prop="roleName" label="角色名称" min-width="140" />
        <el-table-column prop="roleCode" label="角色编码" min-width="140" />
        <el-table-column prop="userCount" label="用户数" width="80" />
        <el-table-column label="授权菜单数" width="100">
          <template #default="{ row }">{{ row.menuIds?.length ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:role:grant'" link type="primary" @click="openMenuDialog(row)">授权菜单</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="该租户暂无角色" :image-size="50" /></template>
      </el-table>
      <template #footer>
        <el-button @click="roleDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 菜单授权 -->
    <el-dialog v-model="menuDialogVisible" :title="`授权菜单：${menuDialogRole?.roleName ?? ''}`" width="480px"
               append-to-body>
      <div class="role-menu-tree">
        <el-tree
          ref="menuTreeRef"
          :data="menuTreeData"
          node-key="id"
          show-checkbox
          :check-strictly="menuCheckStrictly"
          :props="{ label: 'label', children: 'children' }"
        />
      </div>
      <template #footer>
        <el-button @click="menuDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="menuSaving" @click="saveMenus">保存</el-button>
      </template>
    </el-dialog>
  </PageShell>
</template>

<style scoped>
.role-menu-tree {
  max-height: 55vh;
  overflow: auto;
}
</style>
