<script setup lang="ts">
// AI 模型配置页：仅声明页面逻辑与表格列
import { useRouter } from 'vue-router'
import DataTable from '@/components/DataTable/index.vue'
import PageShell from '@/components/PageShell/index.vue'
import { useCrudPage } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import type { AiConfigRow } from './model'

const router = useRouter()

const dict = useDictOptions(['COMMON_STATUS', 'AI_MODEL_TYPE', 'YES_NO'])

const crud = useCrudPage<AiConfigRow>({
  path: '/ai/config',
  searchKeys: ['userId', 'configName', 'modelType', 'status'],
})

const {
  rows, total, currentPage, pageSize, loading, search,
  applySearch, resetSearch, deleteRow,
} = crud

function openCreate() {
  void router.push('/system/aiConfig/new')
}

function openEdit(row: AiConfigRow) {
  void router.push(`/system/aiConfig/${row.id}/edit`)
}
</script>

<template>
  <PageShell title="AI 模型配置" @search="applySearch">
    <template #actions>
      <el-button v-permission="'system:aiConfig:create'" type="primary" @click="openCreate">＋ 新建</el-button>
    </template>

    <template #filters>
      <el-form-item label="用户ID"><el-input v-model="search.userId" clearable /></el-form-item>
      <el-form-item label="配置名称"><el-input v-model="search.configName" clearable /></el-form-item>
      <el-form-item label="模型类型">
        <el-select v-model="search.modelType" placeholder="全部类型" clearable style="width: 140px">
          <el-option v-for="option in dict.optionsOf('AI_MODEL_TYPE')" :key="option.value" :label="option.label"
                     :value="option.value" />
        </el-select>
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
      <el-table-column prop="configCode" label="编码" />
      <el-table-column prop="configName" label="名称" />
      <el-table-column prop="providerCode" label="供应商" />
      <el-table-column prop="modelName" label="模型" />
      <el-table-column prop="apiKeyLast4" label="密钥末位" />
      <el-table-column prop="temperature" label="温度" />
      <el-table-column prop="isDefault" label="默认" width="80">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('YES_NO', row.isDefault)" size="small">
            {{ dict.labelOf('YES_NO', row.isDefault) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="dict.tagOf('COMMON_STATUS', row.status)" size="small">
            {{ dict.labelOf('COMMON_STATUS', row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="router.push(`/system/aiConfig/${row.id}/view`)">查看</el-button>
          <el-button v-permission="'system:aiConfig:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-permission="'system:aiConfig:remove'" link type="danger" @click="deleteRow(row)">删除</el-button>
        </template>
      </el-table-column>
    </DataTable>
  </PageShell>
</template>
