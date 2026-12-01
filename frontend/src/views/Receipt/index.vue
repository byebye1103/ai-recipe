<script lang="ts" setup>
// 菜谱管理页：只保留查询与列表操作，表单与详情均为独立路由页面
import { useRouter } from 'vue-router'
import CellDate from '@/components/CellDate/index.vue'
import CellImage from '@/components/CellImage/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import type { ReceiptRow } from './model'

const router = useRouter()
const dict = useDictOptions(['RECEIPT_STATUS', 'RECEIPT_DIFFICULTY'])

const crud = useCrudPage<ReceiptRow>({
  path: '/receipt',
  searchKeys: ['userId', 'title', 'category', 'status'],
})

const {
  rows, total, currentPage, pageSize, loading, search,
  applySearch, resetSearch, deleteRow,
} = crud

function openCreate() {
  void router.push('/receipt/new')
}

function openEdit(row: ReceiptRow) {
  void router.push(`/receipt/${row.id}/edit`)
}

function openView(row: ReceiptRow) {
  void router.push(`/receipt/${row.id}/view`)
}
</script>

<template>
  <PageShell title="菜谱管理" @search="applySearch">
    <template #actions>
      <el-button v-permission="'system:receipt:create'" type="primary" @click="openCreate">＋ 新建</el-button>
    </template>

    <template #filters>
      <el-form-item label="用户ID">
        <el-input v-model="search.userId" clearable />
      </el-form-item>
      <el-form-item label="菜谱名称">
        <el-input v-model="search.title" clearable />
      </el-form-item>
      <el-form-item label="分类">
        <el-input v-model="search.category" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="search.status" clearable placeholder="全部状态" style="width: 140px">
          <el-option v-for="option in dict.optionsOf('RECEIPT_STATUS')" :key="option.value" :label="option.label"
                     :value="option.value" />
        </el-select>
      </el-form-item>
    </template>

    <template #filter-actions>
      <el-form-item>
        <el-button native-type="submit" type="primary">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <DataTable
      v-model:current="currentPage"
      v-model:page-size="pageSize"
      :data="rows"
      :loading="loading"
      :total="total"
    >
      <el-table-column label="封面" prop="coverUrl" width="90">
        <template #default="{ row }">
          <CellImage :value="row.coverUrl" />
        </template>
      </el-table-column>
      <el-table-column label="菜谱名称" prop="title" />
      <el-table-column label="分类" prop="category" />
      <el-table-column label="难度" prop="difficulty" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('RECEIPT_DIFFICULTY', row.difficulty)" size="small">
            {{ dict.labelOf('RECEIPT_DIFFICULTY', row.difficulty) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="份量" prop="servings" width="80" />
      <el-table-column label="状态" prop="status" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('RECEIPT_STATUS', row.status)" size="small">
            {{ dict.labelOf('RECEIPT_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" prop="gmtCreate">
        <template #default="{ row }">
          <CellDate :value="row.gmtCreate" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openView(row)">查看</el-button>
          <el-button v-permission="'system:receipt:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-permission="'system:receipt:remove'" link type="danger" @click="deleteRow(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>
  </PageShell>

  <!-- 菜谱子菜单（步骤）按目录层级作为嵌套路由渲染 -->
  <router-view />
</template>
