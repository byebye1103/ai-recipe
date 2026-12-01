<script setup lang="ts">
// 租户新增 / 编辑页：独立路由承载，数据与提交由 useCrudForm 提供
import { useCrudForm } from '@/composables/useCrudForm'
import { useDictOptions } from '@/composables/useDictOptions'
import { validateRequired } from '@/composables/useCrudPage'
import TenantForm from '../components/TenantForm.vue'
import type { TenantRow } from '../model'

const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudForm<TenantRow>({
  path: '/tenant',
  defaultForm: () => ({ status: 1 }),
  createOnly: ['tenantCode'],
  validate: (form, editing) => validateRequired(form, [
    { key: 'tenantName', label: '租户名称' },
    { key: 'tenantCode', label: '租户编码', createOnly: true },
  ], editing),
  successMessage: (editing) => (editing ? '租户已更新' : '租户已创建'),
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
</script>

<template>
  <FormPageShell
    :title="readonly ? '租户详情' : editing ? '编辑租户' : '新增租户'"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <TenantForm
      :form="form"
      :errors="errors"
      :editing="editing"
      :readonly="readonly"
      :status-options="dict.optionsOf('COMMON_STATUS')"
    />
  </FormPageShell>
</template>
