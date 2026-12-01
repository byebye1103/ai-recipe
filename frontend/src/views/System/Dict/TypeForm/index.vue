<script setup lang="ts">
// 字典类型 新增 / 编辑 / 查看页；key/value 的管理在字典数据页与类型列抽屉中
import { useCrudForm } from '@/composables/useCrudForm'
import { useDictOptions } from '@/composables/useDictOptions'
import { validateRequired } from '@/composables/useCrudPage'
import type { DictTypeRow } from '@/types/api'
import DictTypeForm from '../components/DictTypeForm.vue'

const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudForm<DictTypeRow>({
  path: '/dict/type',
  defaultForm: () => ({ sortNo: 0, status: 1 }),
  validate: (form, editing) => validateRequired(form, [
    { key: 'dictName', label: '字典名称' },
    { key: 'dictType', label: '类型标识' },
  ], editing),
  backPath: '/system/dict',
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
</script>

<template>
  <FormPageShell
    :title="readonly ? '字典详情' : editing ? '编辑字典类型' : '新增字典类型'"
    :subtitle="editing ? `类型标识：${form.dictType ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <DictTypeForm
      :form="form"
      :errors="errors"
      :readonly="readonly"
      :status-options="dict.optionsOf('COMMON_STATUS')"
    />
  </FormPageShell>
</template>
