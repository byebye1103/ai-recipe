<script setup lang="ts">
// 字典管理：一张字典表，一行一个字典名；类型列可点击抽屉预览该字典全部 key/value
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import { dictValue } from '@/utils/dict'
import type { DictTypeRow } from '@/types/api'
import DictDataDrawer from './components/DictDataDrawer.vue'

const router = useRouter()
const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudPage<DictTypeRow>({
  path: '/dict/type',
  searchKeys: ['keyword', 'status'],
  deleteMessage: (row) => `确认删除字典「${row.dictName ?? ''}」？该字典下若仍有 key/value 项将无法删除。`,
})

const {
  rows, total, currentPage, pageSize, loading, search,
  applySearch, resetSearch, deleteRow,
} = crud

const drawerVisible = ref(false)
const drawerRow = ref<DictTypeRow | null>(null)

function openDrawer(row: DictTypeRow) {
  drawerRow.value = row
  drawerVisible.value = true
}

onMounted(() => {
  void dict.reload()
})
</script>

<template>
  <PageShell title="字典管理" @search="applySearch">
    <template #actions>
      <el-button v-permission="'system:dict:create'" type="primary" @click="router.push('/system/dict/type/new')">
        ＋ 新建字典
      </el-button>
    </template>

    <template #filters>
      <el-form-item label="关键字">
        <el-input v-model="search.keyword" placeholder="字典名称 / 类型标识" clearable />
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
      <el-table-column prop="dictName" label="字典名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="dictType" label="字典类型" min-width="200">
        <template #default="{ row }">
          <span class="link-cell" @click="openDrawer(row)">{{ row.dictType }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
            {{ dict.labelOf('COMMON_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
      <el-table-column prop="gmtCreate" label="创建时间" min-width="160">
        <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/system/dict/type/${row.id}/edit`)">修改</el-button>
          <el-button link type="primary"
                     @click="router.push({ path: '/system/dict/data', query: { dictType: row.dictType } })">
            列表
          </el-button>
          <el-button v-permission="'system:dict:remove'" link type="danger" @click="deleteRow(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>

    <DictDataDrawer v-model:visible="drawerVisible" :row="drawerRow" />
  </PageShell>
</template>

<style scoped>
.link-cell {
  color: var(--primary);
  cursor: pointer;
  font-family: var(--font-mono);
  font-size: var(--fs-xs);
}

.link-cell:hover {
  text-decoration: underline;
}
</style>
