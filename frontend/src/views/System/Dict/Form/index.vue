<script setup lang="ts">
// 字典项 新增 / 编辑 / 查看页
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { dictTypeList } from '@/api/modules'
import { useCrudForm } from '@/composables/useCrudForm'
import { useDictOptions } from '@/composables/useDictOptions'
import { validateRequired } from '@/composables/useCrudPage'
import type { DictTypeRow } from '@/types/api'
import DictForm from '../components/DictForm.vue'
import type { DictRow } from '../model'

const route = useRoute()
const typeOptions = ref<DictTypeRow[]>([])
const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudForm<DictRow>({
  path: '/dict',
  defaultForm: () => ({
    dictType: String(route.query.type ?? ''),
    sortNo: 0,
    status: 1,
    tagType: 'info',
  }),
  validate: (form, editing) => validateRequired(form, [
    { key: 'dictType', label: '所属字典' },
    { key: 'dictCode', label: '字典编码' },
    { key: 'dictLabel', label: '展示文案' },
    { key: 'dictValue', label: '业务值' },
  ], editing),
  backPath: '/system/dict',
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud

async function handleSubmit() {
  await submit()
}

onMounted(async () => {
  typeOptions.value = await dictTypeList()
})
</script>

<template>
  <FormPageShell
    :title="readonly ? '字典项详情' : editing ? '编辑字典项' : '新增字典项'"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="handleSubmit"
  >
    <DictForm
      :form="form"
      :errors="errors"
      :readonly="readonly"
      :type-options="typeOptions"
      :status-options="dict.optionsOf('COMMON_STATUS')"
    />
  </FormPageShell>
</template>
