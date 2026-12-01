<script setup lang="ts">
// 用户新增 / 编辑页：独立路由承载，数据与提交由 useCrudForm 提供
import { useCrudForm } from '@/composables/useCrudForm'
import { useDictOptions } from '@/composables/useDictOptions'
import { validateRequired } from '@/composables/useCrudPage'
import UserForm from '../components/UserForm.vue'
import type { UserRow } from '../model'

const dict = useDictOptions(['USER_STATUS'])

const crud = useCrudForm<UserRow>({
  path: '/user',
  defaultForm: () => ({ status: 1 }),
  createOnly: ['username', 'password'],
  validate: (form, editing) => validateRequired(form, [
    { key: 'username', label: '用户名', createOnly: true },
    { key: 'password', label: '密码', createOnly: true },
  ], editing),
  successMessage: (editing) => (editing ? '用户已更新' : '用户已创建'),
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
</script>

<template>
  <FormPageShell
    :title="readonly ? '用户详情' : editing ? '编辑用户' : '新增用户'"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <UserForm
      :form="form"
      :errors="errors"
      :editing="editing"
      :readonly="readonly"
      :status-options="dict.optionsOf('USER_STATUS')"
    />
  </FormPageShell>
</template>
