<script setup lang="ts">
// 菜谱步骤 新增 / 编辑页：独立路由承载，detail 加载单条步骤
import { computed } from 'vue'
import ImageUpload from '@/components/ImageUpload/index.vue'
import { useCrudForm } from '@/composables/useCrudForm'
import { validateRequired } from '@/composables/useCrudPage'
import type { StepRow } from '../model'

defineOptions({ name: 'StepFormPage' })

const crud = useCrudForm<StepRow>({
  path: '/setup',
  defaultForm: () => ({ stepNo: 1 }),
  validate: (form, editing) => validateRequired(form, [
    { key: 'receiptId', label: '菜谱ID', createOnly: true },
    { key: 'stepNo', label: '步骤序号' },
    { key: 'stepContent', label: '步骤内容' },
  ], editing),
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
const title = computed(() => readonly.value ? '步骤详情' : editing.value ? '编辑菜谱步骤' : '新增菜谱步骤')
</script>

<template>
  <FormPageShell
    :title="title"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <el-form :model="form" label-width="100px" :disabled="readonly">
      <el-form-item v-if="!editing" label="菜谱ID" required :error="errors.receiptId">
        <el-input v-model="form.receiptId" />
      </el-form-item>
      <el-form-item label="前置步骤ID"><el-input v-model="form.preId" /></el-form-item>
      <el-form-item label="步骤序号" required :error="errors.stepNo">
        <el-input v-model="form.stepNo" type="number" :min="0" />
      </el-form-item>
      <el-form-item label="步骤标题"><el-input v-model="form.stepTitle" /></el-form-item>
      <el-form-item label="耗时(秒)"><el-input v-model="form.durationSeconds" type="number" :min="0" /></el-form-item>
      <el-form-item label="步骤内容" required :error="errors.stepContent">
        <el-input v-model="form.stepContent" type="textarea" :rows="4" />
      </el-form-item>
      <el-form-item label="步骤图片">
        <ImageUpload v-model="form.imageUrl" :disabled="readonly" />
      </el-form-item>
    </el-form>
  </FormPageShell>
</template>
