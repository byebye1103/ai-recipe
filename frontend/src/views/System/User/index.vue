<script setup lang="ts">
// 用户管理页：左侧租户树 + 右侧用户表格；租户用户仅见自身租户
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import TenantPicker from '@/components/TenantPicker/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import { visibleTenants, type TenantOption } from '@/api/modules'
import { useAuthStore } from '@/stores/auth'
import type { UserRow } from './model'

const router = useRouter()
const auth = useAuthStore()
const dict = useDictOptions(['USER_STATUS'])

const crud = useCrudPage<UserRow>({
  path: '/user',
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
  void router.push('/system/user/new')
}

function openEdit(row: UserRow) {
  void router.push(`/system/user/${row.id}/edit`)
}
</script>

<template>
  <div class="user-layout">
    <TenantPicker
      v-model="selectedTenantId"
      :tenants="tenants"
      :all-label="auth.isPlatformAdmin ? '全部用户' : ''"
      :show-all="auth.isPlatformAdmin"
      :loading="treeLoading"
      @change="onTenantChange"
    />

    <div class="user-main">
      <PageShell title="用户管理" @search="applySearch">
        <template #actions>
          <el-button v-permission="'system:user:create'" type="primary" @click="openCreate">＋ 新建</el-button>
        </template>

        <template #filters>
          <el-form-item label="关键词">
            <el-input v-model="search.keyword" placeholder="用户名/昵称" clearable />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="search.status" placeholder="全部状态" clearable style="width: 140px">
              <el-option v-for="option in dict.optionsOf('USER_STATUS')" :key="option.value" :label="option.label"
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
          <el-table-column prop="username" label="用户名" width="160" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column prop="roleNames" label="角色" width="160">
            <template #default="{ row }">{{ (row.roleNames ?? []).join('、') || '—' }}</template>
          </el-table-column>
          <el-table-column prop="tenantName" label="归属租户" width="140" />
          <el-table-column prop="email" label="邮箱" />
          <el-table-column prop="phone" label="手机号" />
          <el-table-column prop="status" label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="dict.tagOf('USER_STATUS', row.status)" size="small">
                {{ dict.labelOf('USER_STATUS', row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="lastLoginTime" label="最后登录">
            <template #default="{ row }"><CellDate :value="row.lastLoginTime" /></template>
          </el-table-column>
          <el-table-column prop="gmtCreate" label="创建时间">
            <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
          </el-table-column>
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button link type="primary" @click="router.push(`/system/user/${row.id}/view`)">查看</el-button>
              <el-button v-permission="'system:user:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button v-permission="'system:user:remove'" link type="danger" @click="deleteRow(row)">删除</el-button>
            </template>
          </el-table-column>
        </DataTable>
      </PageShell>
    </div>
  </div>
</template>

<style scoped>
/* 原全局满高规则 .shell__content > .page-shell:only-child 因多包了一层而失效，
   这里让新布局容器自行撑满主内容区，并把满高继续传给内部 page-shell */
.user-layout {
  display: flex;
  gap: 12px;
  height: 100%;
  min-height: 0;
}

.user-main {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  min-height: 0;
}

.user-main > :deep(.page-shell) {
  flex: 1;
  min-height: 0;
}

/* 窄屏：租户条在上、表格在下，表格获得完整宽度 */
@media (max-width: 900px) {
  .user-layout {
    gap: 8px;
    flex-direction: column;
  }
}
</style>
