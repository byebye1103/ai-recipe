<script setup lang="ts">
// 菜谱步骤管理页
import { useRouter } from 'vue-router'
import CellDate from '@/components/CellDate/index.vue'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import type { StepRow } from './model'

const router = useRouter()

const crud = useCrudPage<StepRow>({
  path: '/setup',
  searchKeys: ['receiptId'],
})

const {
  rows, total, currentPage, pageSize, loading, search,
  applySearch, resetSearch, deleteRow,
} = crud

function openCreate() {
  void router.push('/receipt/setup/new')
}

function openEdit(row: StepRow) {
  void router.push(`/receipt/setup/${row.id}/edit`)
}
</script>

<template>
  <PageShell title="菜谱步骤" @search="applySearch">
    <template #actions>
      <el-button v-permission="'system:receipt:edit'" type="primary" @click="openCreate">＋ 新建</el-button>
    </template>

    <template #filters>
      <el-form-item label="菜谱ID">
        <el-input v-model="search.receiptId" clearable />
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
      <el-table-column prop="receiptId" label="菜谱ID" width="160" />
      <el-table-column prop="stepNo" label="步骤序号" width="100" />
      <el-table-column prop="stepTitle" label="步骤标题" />
      <el-table-column prop="stepContent" label="步骤内容" />
      <el-table-column prop="durationSeconds" label="耗时(秒)" />
      <el-table-column prop="gmtCreate" label="创建时间">
        <template #default="{ row }"><CellDate :value="row.gmtCreate" /></template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/receipt/setup/${row.id}/view`)">查看</el-button>
          <el-button v-permission="'system:receipt:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-permission="'system:receipt:edit'" link type="danger" @click="deleteRow(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>
  </PageShell>
</template>
