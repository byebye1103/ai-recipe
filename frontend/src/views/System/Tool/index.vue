<script setup lang="ts">
// 工具管理页：超管维护全局工具定义，并按租户分配工具
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/api/request'
import PageShell from '@/components/PageShell/index.vue'
import TenantPicker from '@/components/TenantPicker/index.vue'
import { useConfirm } from '@/composables/useConfirm'
import { useDictOptions } from '@/composables/useDictOptions'
import { useToast } from '@/composables/useToast'
import {
  assignTenantTools, tenantToolIds, visibleTenants, type TenantOption, type ToolRow,
} from '@/api/modules'
import { useAuthStore } from '@/stores/auth'
import { dictValue } from '@/utils/dict'

defineOptions({ name: 'ToolManagement' })

const router = useRouter()
const confirm = useConfirm()
const toast = useToast()
const dict = useDictOptions(['COMMON_STATUS'])
const auth = useAuthStore()

const rows = ref<ToolRow[]>([])
const loading = ref(false)
const keyword = ref('')
const status = ref<number | null>(null)

const toolTypeTag = (value: string) =>
  value === 'builtin' ? 'primary' : value === 'mcp' ? 'warning' : 'success'
const toolTypeLabel = (value: string) =>
  value === 'builtin' ? '内置' : value === 'mcp' ? 'MCP 服务' : 'HTTP 接口'

async function load() {
  loading.value = true
  try {
    const response = await request.get<{ data: ToolRow[] }>('/tool/list', {
      params: {
        keyword: keyword.value || undefined,
        status: status.value ?? undefined,
      },
    })
    rows.value = response.data.data ?? []
  } finally {
    loading.value = false
  }
}

function handleReset() {
  keyword.value = ''
  status.value = null
  void load()
}

function openCreate() {
  void router.push('/system/tool/new')
}

function openEdit(row: ToolRow) {
  void router.push(`/system/tool/${row.id}/edit`)
}

async function removeRow(row: ToolRow) {
  const ok = await confirm.confirm({
    title: '删除工具',
    message: `确认删除工具「${row.name}」？其租户分配与角色授权将一并清空。`,
    confirmText: '删除',
    danger: true,
  })
  if (!ok) return
  await request.delete(`/tool/${row.id}`)
  toast.success('工具已删除')
  await load()
}

// ===== 租户分配对话框（超管） =====
const assignVisible = ref(false)
const assignLoading = ref(false)
const assignSaving = ref(false)
const tenants = ref<TenantOption[]>([])
const assignTenantId = ref<string>('')
const assignOptions = ref<ToolRow[]>([])
const assignChecked = ref<string[]>([])

const assignTenantName = computed(
  () => tenants.value.find((tenant) => tenant.id === assignTenantId.value)?.tenantName ?? '',
)

onMounted(async () => {
  void load()
  tenants.value = await visibleTenants()
})

async function openAssign() {
  assignVisible.value = true
  assignLoading.value = true
  try {
    const response = await request.get<{ data: ToolRow[] }>('/tool/list', { params: { status: 1 } })
    assignOptions.value = response.data.data ?? []
    if (tenants.value.length) await switchTenant(tenants.value[0].id)
  } finally {
    assignLoading.value = false
  }
}

async function switchTenant(tenantId: string) {
  assignTenantId.value = tenantId
  assignChecked.value = tenantId ? await tenantToolIds(tenantId) : []
}

async function saveAssign() {
  if (!assignTenantId.value) return
  assignSaving.value = true
  try {
    await assignTenantTools(assignTenantId.value, assignChecked.value)
    toast.success(`已保存「${assignTenantName.value}」的工具分配`)
    assignVisible.value = false
  } finally {
    assignSaving.value = false
  }
}
</script>

<template>
  <PageShell title="工具管理" @search="load">
    <template #actions>
      <el-button v-permission="'system:tool:assign'" @click="openAssign">分配给租户</el-button>
      <el-button v-permission="'system:tool:create'" type="primary" @click="openCreate">＋ 新增工具</el-button>
    </template>

    <template #filters>
      <el-form-item label="关键词">
        <el-input v-model="keyword" placeholder="工具名称/编码" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="option in dict.optionsOf('COMMON_STATUS')" :key="option.value" :label="option.label"
                     :value="dictValue(option)" />
        </el-select>
      </el-form-item>
    </template>

    <template #filter-actions>
      <el-form-item>
        <el-button type="primary" native-type="submit">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="rows" v-loading="loading" style="width: 100%">
      <el-table-column prop="name" label="工具名称" min-width="140" />
      <el-table-column prop="code" label="编码" min-width="150" />
      <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
      <el-table-column label="类型" width="110">
        <template #default="{ row }">
          <el-tag :type="toolTypeTag(row.toolType)" size="small">{{ toolTypeLabel(row.toolType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="endpoint" label="端点" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ row.endpoint || '—' }}</template>
      </el-table-column>
      <el-table-column prop="sortNo" label="排序" width="70" />
      <el-table-column label="二次确认" width="90">
        <template #default="{ row }">
          <el-tag :type="row.requireConfirm === 1 ? 'warning' : 'info'" size="small">
            {{ row.requireConfirm === 1 ? '开启' : '关闭' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
            {{ dict.labelOf('COMMON_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/system/tool/${row.id}/view`)">查看</el-button>
          <el-button v-permission="'system:tool:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-permission="'system:tool:remove'" link type="danger" @click="removeRow(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无工具" :image-size="60" /></template>
    </el-table>

    <el-dialog title="分配工具给租户" v-model="assignVisible" width="680px" v-loading="assignLoading">
      <div class="tool-assign">
        <aside class="tool-assign__tenants">
          <TenantPicker
            v-model="assignTenantId"
            :tenants="tenants"
            :show-all="false"
            @change="(id: string) => switchTenant(id)"
          />
        </aside>
        <div class="tool-assign__tools">
          <el-checkbox-group v-model="assignChecked">
            <el-checkbox v-for="tool in assignOptions" :key="tool.id" :value="tool.id" class="tool-assign__item">
              <span class="tool-assign__name">{{ tool.name }}</span>
              <span class="tool-assign__desc">{{ tool.description }}</span>
            </el-checkbox>
          </el-checkbox-group>
          <el-empty v-if="!assignOptions.length" description="暂无启用中的工具" :image-size="60" />
        </div>
      </div>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="assignSaving" :disabled="!assignTenantId" @click="saveAssign">
          保存
        </el-button>
      </template>
    </el-dialog>
  </PageShell>
</template>

<style scoped>
.tool-assign {
  display: flex;
  gap: 16px;
  min-height: 320px;
}

.tool-assign__tenants {
  width: 220px;
  flex-shrink: 0;
}

.tool-assign__tools {
  flex: 1;
  min-width: 0;
  max-height: 55vh;
  overflow: auto;
}

/* 窄屏：弹窗内租户条在上、工具列表在下 */
@media (max-width: 640px) {
  .tool-assign {
    flex-direction: column;
    gap: 12px;
  }

  .tool-assign__tenants {
    width: 100%;
    flex-shrink: 1;
  }
}

.tool-assign__item {
  display: flex;
  width: 100%;
  align-items: flex-start;
}

.tool-assign__name {
  font-weight: 500;
}

.tool-assign__desc {
  margin-left: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}
</style>
