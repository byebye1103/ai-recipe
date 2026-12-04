<script setup lang="ts">
// 角色管理页：左侧租户树 + 右侧角色列表 + 菜单授权/分配用户对话框
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { ElTree } from 'element-plus'
import CellDate from '@/components/CellDate/index.vue'
import ClickTransfer from '@/components/ClickTransfer/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import TenantPicker from '@/components/TenantPicker/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import { useToast } from '@/composables/useToast'
import {
  assignRoleMenus, assignRoleTools, assignRoleUsers, assignableMenus, assignableTools,
  candidateUsers, roleToolIds, roleUserIds, visibleTenants, type TenantOption, type ToolRow,
} from '@/api/modules'
import { useAuthStore } from '@/stores/auth'
import type { MenuTreeNode, RoleRow } from './model'

const router = useRouter()
const auth = useAuthStore()
const toast = useToast()
const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudPage<RoleRow>({
  path: '/role',
  searchKeys: ['keyword', 'status', 'tenantId'],
})

const {
  rows, total, currentPage, pageSize, loading, search,
  applySearch, deleteRow, load,
} = crud

// ===== 左侧租户树 =====
const ALL = '__ALL__'
const tenants = ref<TenantOption[]>([])
const treeLoading = ref(false)
const selectedTenantId = ref<string>(ALL)

/** 当前树选中的租户（"全部"时为空），分配用户候选按它过滤 */
const currentTenantId = computed(() => (selectedTenantId.value === ALL ? undefined : selectedTenantId.value))

onMounted(async () => {
  treeLoading.value = true
  try {
    tenants.value = await visibleTenants()
    // 租户用户默认选中自身租户；超管默认"全部"
    if (!auth.isPlatformAdmin && tenants.value.length) {
      selectedTenantId.value = tenants.value[0].id
      search.tenantId = tenants.value[0].id
      await load()
    }
  } finally {
    treeLoading.value = false
  }
})

function onTenantChange(id: string) {
  selectedTenantId.value = id
  search.tenantId = id === ALL ? undefined : id
  currentPage.value = 1
  void load()
}

function handleReset() {
  search.keyword = undefined
  search.status = undefined
  currentPage.value = 1
  void load()
}

function openCreate() {
  void router.push('/system/role/new')
}

function openEdit(row: RoleRow) {
  void router.push(`/system/role/${row.id}/edit`)
}

// ===== 菜单授权对话框 =====
const menuDialogVisible = ref(false)
const menuDialogRole = ref<RoleRow | null>(null)
const menuTreeData = ref<MenuTreeNode[]>([])
const menuTreeRef = ref<InstanceType<typeof ElTree>>()
const menuSaving = ref(false)
/** 回显时开启精确模式，避免父节点 ID 级联勾选全部子节点 */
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
  // 等待树渲染完成后再设置勾选，避免 default-check 时机问题
  await nextTick()
  // 库中存有半选父节点 ID；级联模式下 setCheckedKeys(父ID) 会勾选其全部子节点，
  // 先以 check-strictly 精确回显，再恢复级联
  menuCheckStrictly.value = true
  await nextTick()
  menuTreeRef.value?.setCheckedKeys(row.menuIds ?? [])
  menuCheckStrictly.value = false
}

async function saveMenus() {
  if (!menuDialogRole.value?.id || !menuTreeRef.value) return
  menuSaving.value = true
  try {
    // 勾选叶子 + 半选父级全量提交，后端全量替换
    const checked = menuTreeRef.value.getCheckedKeys(false) as string[]
    const halfChecked = menuTreeRef.value.getHalfCheckedKeys() as string[]
    await assignRoleMenus(String(menuDialogRole.value.id), [...checked, ...halfChecked])
    toast.success('菜单授权已保存')
    menuDialogVisible.value = false
    await load()
  } finally {
    menuSaving.value = false
  }
}

// ===== 工具授权对话框 =====
const toolDialogVisible = ref(false)
const toolDialogRole = ref<RoleRow | null>(null)
const toolOptions = ref<ToolRow[]>([])
const toolChecked = ref<string[]>([])
const toolSaving = ref(false)

async function openToolDialog(row: RoleRow) {
  toolDialogRole.value = row
  toolDialogVisible.value = true
  const [tools, current] = await Promise.all([
    assignableTools(),
    roleToolIds(String(row.id)),
  ])
  toolOptions.value = tools
  toolChecked.value = current
}

async function saveTools() {
  if (!toolDialogRole.value?.id) return
  toolSaving.value = true
  try {
    await assignRoleTools(String(toolDialogRole.value.id), toolChecked.value)
    toast.success('工具授权已保存')
    toolDialogVisible.value = false
    await load()
  } finally {
    toolSaving.value = false
  }
}

// ===== 分配用户对话框 =====
const userDialogVisible = ref(false)
const userDialogRole = ref<RoleRow | null>(null)
const userTransferData = ref<{ key: string; label: string }[]>([])
const userTargetKeys = ref<string[]>([])
const userSaving = ref(false)
const userDialogLoaded = ref(false)

async function openUserDialog(row: RoleRow) {
  userDialogRole.value = row
  userDialogVisible.value = true
  userDialogLoaded.value = false
  const [users, current] = await Promise.all([
    candidateUsers(currentTenantId.value),
    roleUserIds(String(row.id)),
  ])
  userTransferData.value = users.map((u) => ({
    key: String(u.id),
    label: `${u.nickname || u.username}（${u.username}）`,
  }))
  userTargetKeys.value = current
  userDialogLoaded.value = true
}

async function saveUsers() {
  if (!userDialogRole.value?.id) return
  userSaving.value = true
  try {
    await assignRoleUsers(String(userDialogRole.value.id), userTargetKeys.value)
    toast.success('用户分配已保存')
    userDialogVisible.value = false
    await load()
  } finally {
    userSaving.value = false
  }
}

const activeDialogRoleName = computed(() => menuDialogRole.value?.roleName ?? userDialogRole.value?.roleName ?? '')
</script>

<template>
  <div class="role-layout">
    <TenantPicker
      v-model="selectedTenantId"
      :tenants="tenants"
      :all-label="auth.isPlatformAdmin ? '全部角色' : ''"
      :show-all="auth.isPlatformAdmin"
      :loading="treeLoading"
      @change="onTenantChange"
    />

    <div class="role-main">
      <PageShell title="角色管理" @search="applySearch">
        <template #actions>
          <el-button v-permission="'system:role:create'" type="primary" @click="openCreate">＋ 新建角色</el-button>
        </template>

        <template #filters>
          <el-form-item label="关键词">
            <el-input v-model="search.keyword" placeholder="角色名称/编码" clearable />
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
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </template>

        <DataTable
          :data="rows"
          :loading="loading"
          :total="total"
          v-model:current="currentPage"
          v-model:page-size="pageSize"
        >
          <el-table-column prop="roleName" label="角色名称" min-width="140" />
          <el-table-column prop="roleCode" label="角色编码" width="150" />
          <el-table-column prop="sortNo" label="排序" width="80" />
          <el-table-column prop="userCount" label="用户数" width="90" />
          <el-table-column prop="status" label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
                {{ dict.labelOf('COMMON_STATUS', row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
          <el-table-column prop="gmtCreate" label="创建时间" width="170">
            <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
          </el-table-column>
          <el-table-column label="操作" width="280" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="router.push(`/system/role/${row.id}/view`)">查看</el-button>
              <el-button v-permission="'system:role:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button v-permission="'system:role:grant'" link type="primary" @click="openMenuDialog(row)">授权菜单</el-button>
              <el-button v-permission="'system:role:grant'" link type="primary" @click="openToolDialog(row)">授权工具</el-button>
              <el-button v-permission="'system:role:grant'" link type="primary" @click="openUserDialog(row)">分配用户</el-button>
              <el-button v-if="row.roleCode !== 'SUPER_ADMIN'" v-permission="'system:role:remove'" link type="danger"
                         @click="deleteRow(row)">删除</el-button>
            </template>
          </el-table-column>
        </DataTable>

        <el-dialog v-model="menuDialogVisible" :title="`授权菜单：${activeDialogRoleName}`" width="480px">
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

        <el-dialog v-model="toolDialogVisible" :title="`授权工具：${activeDialogRoleName}`" width="560px">
          <div class="role-tool-list">
            <el-checkbox-group v-model="toolChecked">
              <el-checkbox v-for="tool in toolOptions" :key="tool.id" :value="tool.id" class="role-tool-item">
                <span class="role-tool-item__name">{{ tool.name }}</span>
                <span class="role-tool-item__code">{{ tool.code }}</span>
                <span class="role-tool-item__desc">{{ tool.description }}</span>
              </el-checkbox>
            </el-checkbox-group>
            <el-empty v-if="!toolOptions.length" description="暂无可授权工具" :image-size="60" />
          </div>
          <template #footer>
            <el-button @click="toolDialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="toolSaving" @click="saveTools">保存</el-button>
          </template>
        </el-dialog>

        <el-dialog v-model="userDialogVisible" :title="`分配用户：${activeDialogRoleName}`" width="680px">
          <ClickTransfer
            v-if="userDialogLoaded"
            v-model="userTargetKeys"
            :data="userTransferData"
            :titles="['候选人员', '已绑定']"
            placeholder="搜索用户"
          />
          <template #footer>
            <el-button @click="userDialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="userSaving" @click="saveUsers">保存</el-button>
          </template>
        </el-dialog>
      </PageShell>
    </div>
  </div>
</template>

<style scoped>
/* 与用户页一致：布局容器自行撑满主内容区（全局 :only-child 满高规则因多包一层失效） */
.role-layout {
  display: flex;
  gap: 12px;
  height: 100%;
  min-height: 0;
}

.role-main {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  min-height: 0;
}

.role-main > :deep(.page-shell) {
  flex: 1;
  min-height: 0;
}

/* 窄屏：租户条在上、表格在下，表格获得完整宽度 */
@media (max-width: 900px) {
  .role-layout {
    gap: 8px;
    flex-direction: column;
  }
}

/* 菜单树全展开时很长，限高内部滚动 */
.role-menu-tree {
  max-height: 55vh;
  overflow: auto;
}

/* 工具授权：名称 + 编码一行，描述换行灰字 */
.role-tool-list {
  max-height: 55vh;
  overflow: auto;
}

.role-tool-item {
  display: flex;
  width: 100%;
  align-items: flex-start;
}

.role-tool-item__name {
  font-weight: 500;
}

.role-tool-item__code {
  margin-left: 8px;
  font-family: var(--font-mono, monospace);
  font-size: 12px;
}

.role-tool-item__desc {
  margin-left: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
