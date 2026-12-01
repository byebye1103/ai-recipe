<script setup lang="ts">
// 角色新增 / 编辑页：独立路由承载，数据与提交由 useCrudForm 提供
import { useCrudForm } from '@/composables/useCrudForm'
import { useDictOptions } from '@/composables/useDictOptions'
import { validateRequired } from '@/composables/useCrudPage'
import RoleForm from '../components/RoleForm.vue'
import type { RoleRow } from '../model'

const dict = useDictOptions(['COMMON_STATUS'])

const crud = useCrudForm<RoleRow>({
  path: '/role',
  defaultForm: () => ({ status: 1, sortNo: 0 }),
  createOnly: ['roleCode'],
  updateHidden: ['userCount'],
  validate: (form, editing) => validateRequired(form, [
    { key: 'roleName', label: '角色名称' },
    { key: 'roleCode', label: '角色编码', createOnly: true },
  ], editing),
  successMessage: (editing) => (editing ? '角色已更新' : '角色已创建'),
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
</script>

<template>
  <FormPageShell
    :title="readonly ? '角色详情' : editing ? '编辑角色' : '新增角色'"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <RoleForm
      :form="form"
      :errors="errors"
      :editing="editing"
      :readonly="readonly"
      :status-options="dict.optionsOf('COMMON_STATUS')"
    />
  </FormPageShell>
</template>
