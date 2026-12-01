<script setup lang="ts">
// 字典数据管理页：一个字典类型下的 key/value 列表（对齐若依 dict-data 页）
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import { dictTypeList } from '@/api/modules'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import { dictValue } from '@/utils/dict'
import type { DictTypeRow, Row } from '@/types/api'

const route = useRoute()
const router = useRouter()
const dict = useDictOptions(['COMMON_STATUS'])

const dictType = String(route.query.dictType ?? '')
const current = ref<DictTypeRow | null>(null)

const crud = useCrudPage<Row>({
  path: '/dict',
  searchKeys: ['keyword', 'status'],
  fixedParams: { dictType },
  deleteMessage: (row) => `确认删除字典项 key=${row.dictCode}（${row.dictLabel}）？此操作不可撤销。`,
})

const { rows, total, currentPage, pageSize, loading, search, applySearch, deleteRow } = crud

/** 页面自身重置：保留当前字典类型，只清关键字与状态 */
function resetSearch() {
  search.keyword = undefined
  search.status = undefined
  applySearch()
}

function openCreate() {
  router.push({ path: '/system/dict/new', query: { type: dictType } })
}

const pageInfo = computed(() => [
  { label: '字典名称', value: current.value?.dictName ?? '' },
  { label: '字典类型', value: dictType, mono: true },
])

onMounted(async () => {
  if (!dictType) return
  const types = await dictTypeList()
  current.value = types.find((item) => item.dictType === dictType) ?? null
})
</script>

<template>
  <PageShell title="字典数据" @search="applySearch">
    <template #actions>
      <el-button v-permission="'system:dict:create'" type="primary" @click="openCreate">＋ 新增字典项</el-button>
    </template>

    <template #stats>
      <div class="dict-data__meta">
        <div v-for="item in pageInfo" :key="item.label" class="dict-data__meta-item">
          <span class="dict-data__meta-label">{{ item.label }}</span>
          <span class="dict-data__meta-value" :class="{ 'is-mono': item.mono }">{{ item.value }}</span>
        </div>
      </div>
    </template>

    <template #filters>
      <el-form-item label="关键字">
        <el-input v-model="search.keyword" placeholder="字典标签 / 键值" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="search.status" clearable placeholder="全部状态" style="width: 140px">
          <el-option v-for="option in dict.optionsOf('COMMON_STATUS')" :key="option.value"
                     :label="option.label" :value="dictValue(option)" />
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
      <el-table-column prop="dictCode" label="编码" width="140" />
      <el-table-column prop="dictLabel" label="字典标签" min-width="160">
        <template #default="{ row }">
          <el-tag v-if="row.tagType && row.tagType !== 'info'" :type="row.tagType" size="small">
            {{ row.dictLabel }}
          </el-tag>
          <span v-else>{{ row.dictLabel }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="dictValue" label="键值" min-width="140" />
      <el-table-column prop="sortNo" label="排序" width="80" />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
            {{ dict.labelOf('COMMON_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="gmtCreate" label="创建时间" min-width="160">
        <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/system/dict/${row.id}/edit`)">修改</el-button>
          <el-button v-permission="'system:dict:remove'" link type="danger" @click="deleteRow(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>
  </PageShell>
</template>

<style scoped>
.dict-data__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.dict-data__meta-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background: var(--surface);
  padding: var(--space-2) var(--space-3);
}

.dict-data__meta-label {
  color: var(--text-4);
  font-size: var(--fs-xs);
}

.dict-data__meta-value {
  color: var(--text-1);
  font-size: var(--fs-sm);
  font-weight: 600;
}

.dict-data__meta-value.is-mono {
  font-family: var(--font-mono);
  font-weight: 500;
}
</style>
