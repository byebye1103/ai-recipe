<script setup lang="ts">
// Token 额度管理：左租户树 + 右人员额度表，支持额度调整与变更记录
import { onMounted, ref, watch } from 'vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import TenantPicker from '@/components/TenantPicker/index.vue'
import CellDate from '@/components/CellDate/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useToast } from '@/composables/useToast'
import {
  quotaAdjust, quotaLogs, visibleTenants,
  type QuotaLogRow, type QuotaRow, type TenantOption,
} from '@/api/modules'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const toast = useToast()

const crud = useCrudPage<QuotaRow>({
  path: '/quota',
  searchKeys: ['tenantId', 'keyword'],
})
const { rows, total, currentPage, pageSize, loading, search, applySearch, load } = crud

// ===== 左侧租户树 =====
const ALL = '__ALL__'
const tenants = ref<TenantOption[]>([])
const treeLoading = ref(false)
const selectedTenantId = ref<string>(ALL)

onMounted(async () => {
  treeLoading.value = true
  try {
    tenants.value = await visibleTenants()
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
  currentPage.value = 1
  void load()
}

// ===== 调整额度弹窗 =====
const adjustVisible = ref(false)
const adjustRow = ref<QuotaRow | null>(null)
const adjustDelta = ref<number>(0)
const adjustRemark = ref('')
const adjustSaving = ref(false)

function openAdjust(row: QuotaRow) {
  adjustRow.value = row
  adjustDelta.value = 0
  adjustRemark.value = ''
  adjustVisible.value = true
}

async function saveAdjust() {
  if (!adjustRow.value || adjustDelta.value === 0) return
  adjustSaving.value = true
  try {
    await quotaAdjust(adjustRow.value.userId, adjustDelta.value, adjustRemark.value || undefined)
    toast.success('额度已调整')
    adjustVisible.value = false
    await load()
  } finally {
    adjustSaving.value = false
  }
}

// ===== 变更记录抽屉 =====
const logVisible = ref(false)
const logRow = ref<QuotaRow | null>(null)
const logRows = ref<QuotaLogRow[]>([])
const logTotal = ref(0)
const logPage = ref(1)
const logPageSize = ref(10)
const logLoading = ref(false)

async function loadLogs() {
  if (!logRow.value) return
  logLoading.value = true
  try {
    const result = await quotaLogs({
      currentPage: logPage.value,
      pageSize: logPageSize.value,
      userId: logRow.value.userId,
    })
    logRows.value = result.records ?? []
    logTotal.value = result.total ?? 0
  } finally {
    logLoading.value = false
  }
}

function openLogs(row: QuotaRow) {
  logRow.value = row
  logPage.value = 1
  logVisible.value = true
  void loadLogs()
}

// 抽屉分页：v-model 更新 logPage 后自动重载
watch(logPage, () => { void loadLogs() })

function fmt(n: number | null | undefined): string {
  return (n ?? 0).toLocaleString('zh-CN')
}

function changeTypeName(type: number): string {
  return type === 1 ? '增加' : type === 2 ? '扣减' : '初始化'
}

function changeTypeTag(type: number): 'success' | 'danger' | 'info' {
  return type === 1 ? 'success' : type === 2 ? 'danger' : 'info'
}
</script>

<template>
  <div class="quota-layout">
    <TenantPicker
      v-model="selectedTenantId"
      :tenants="tenants"
      :all-label="auth.isPlatformAdmin ? '全部人员' : ''"
      :show-all="auth.isPlatformAdmin"
      :loading="treeLoading"
      @change="onTenantChange"
    />

    <div class="quota-main">
      <PageShell title="人员额度管理" @search="applySearch">
        <template #filters>
          <el-form-item label="关键词">
            <el-input v-model="search.keyword" placeholder="用户名/昵称" clearable />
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
          <el-table-column prop="username" label="用户名" width="150" />
          <el-table-column prop="nickname" label="昵称" min-width="120" />
          <el-table-column prop="tenantName" label="归属租户" width="140" />
          <el-table-column prop="totalQuota" label="总额度" width="140" align="right">
            <template #default="{ row }">{{ fmt(row.totalQuota) }}</template>
          </el-table-column>
          <el-table-column prop="availableQuota" label="可用额度" width="140" align="right">
            <template #default="{ row }">
              <span :class="{ 'quota-empty': row.availableQuota <= 0 }">{{ fmt(row.availableQuota) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="usedQuota" label="已用额度" width="140" align="right">
            <template #default="{ row }">{{ fmt(row.usedQuota) }}</template>
          </el-table-column>
          <el-table-column prop="gmtModified" label="更新时间" width="170">
            <template #default="{ row }"><CellDate :value="row.gmtModified" /></template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <el-button v-permission="'system:quota:adjust'" link type="primary" @click="openAdjust(row)">调整额度</el-button>
              <el-button link type="primary" @click="openLogs(row)">变更记录</el-button>
            </template>
          </el-table-column>
        </DataTable>

        <!-- 调整额度弹窗 -->
        <el-dialog v-model="adjustVisible" title="调整额度" width="440px">
          <div v-if="adjustRow" class="adjust-body">
            <div class="adjust-target">{{ adjustRow.nickname || adjustRow.username }}（{{ adjustRow.username }}）</div>
            <div class="adjust-current">
              当前可用：<strong>{{ fmt(adjustRow.availableQuota) }}</strong>　总额度：<strong>{{ fmt(adjustRow.totalQuota) }}</strong>
            </div>
            <el-form-item label="调整值">
              <el-input-number v-model="adjustDelta" :step="1000" controls-position="right" style="width: 100%" />
              <div class="adjust-hint">正数为增加额度，负数为扣减额度</div>
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="adjustRemark" placeholder="可选，记录调整原因" />
            </el-form-item>
          </div>
          <template #footer>
            <el-button @click="adjustVisible = false">取消</el-button>
            <el-button type="primary" :loading="adjustSaving" :disabled="!adjustDelta" @click="saveAdjust">保存</el-button>
          </template>
        </el-dialog>

        <!-- 变更记录抽屉 -->
        <el-drawer v-model="logVisible" :title="`变更记录：${logRow?.nickname || logRow?.username || ''}`" size="960px">
          <DataTable
            :data="logRows"
            :loading="logLoading"
            :total="logTotal"
            v-model:current="logPage"
            v-model:page-size="logPageSize"
            :show-index="false"
          >
            <el-table-column prop="changeType" label="类型" width="80">
              <template #default="{ row }">
                <el-tag :type="changeTypeTag(row.changeType)" size="small">{{ changeTypeName(row.changeType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="changeAmount" label="变动额度" width="110" align="right">
              <template #default="{ row }">{{ fmt(row.changeAmount) }}</template>
            </el-table-column>
            <el-table-column prop="beforeAvailable" label="变动前可用" width="110" align="right">
              <template #default="{ row }">{{ fmt(row.beforeAvailable) }}</template>
            </el-table-column>
            <el-table-column prop="afterAvailable" label="变动后可用" width="110" align="right">
              <template #default="{ row }">{{ fmt(row.afterAvailable) }}</template>
            </el-table-column>
            <el-table-column prop="operatorName" label="操作人" width="110" />
            <el-table-column prop="gmtCreate" label="操作时间" width="160">
              <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="200">
              <template #default="{ row }">
                <span class="log-remark">{{ row.remark || '—' }}</span>
              </template>
            </el-table-column>
          </DataTable>
        </el-drawer>
      </PageShell>
    </div>
  </div>
</template>

<style scoped>
.quota-layout {
  display: flex;
  gap: 12px;
  height: 100%;
  min-height: 0;
}

.quota-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}

.quota-main > :deep(.page-shell) {
  flex: 1;
  min-height: 0;
}

/* 窄屏：租户条在上、表格在下，表格获得完整宽度 */
@media (max-width: 900px) {
  .quota-layout {
    gap: 8px;
    flex-direction: column;
  }
}

.quota-empty {
  color: var(--danger);
  font-weight: 600;
}

.adjust-body {
  padding: 4px 0;
}

.adjust-target {
  margin-bottom: 8px;
  font-size: var(--fs-lg);
  font-weight: 600;
  color: var(--text-1);
}

.adjust-current {
  margin-bottom: 16px;
  padding: 10px 12px;
  border-radius: var(--radius-control);
  background: var(--surface-subtle);
  color: var(--text-2);
  font-size: var(--fs-sm);
}

.adjust-current strong {
  color: var(--primary);
}

.adjust-hint {
  margin-top: 4px;
  color: var(--text-3);
  font-size: var(--fs-xs);
}

.log-remark {
  display: block;
  white-space: normal;
  word-break: break-word;
  line-height: 1.5;
}
</style>
