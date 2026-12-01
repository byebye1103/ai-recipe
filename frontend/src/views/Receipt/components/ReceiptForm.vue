<script setup lang="ts">
// 菜谱表单内容：左侧基础信息 + 右侧步骤编辑器
import ImageUpload from '@/components/ImageUpload/index.vue'
import StepEditor from './StepEditor.vue'
import type { DictOption } from '@/types/api'
import { dictValue } from '@/utils/dict'
import type { ReceiptRow } from '../model'

defineOptions({ name: 'ReceiptForm' })

defineProps<{
  form: ReceiptRow
  errors: Record<string, string>
  editing: boolean
  difficultyOptions: DictOption[]
  statusOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-row :gutter="16">
    <el-col :span="12">
      <el-form :model="form" label-width="100px" :disabled="readonly">
        <el-form-item :error="errors.title" label="菜谱名称" required>
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="form.category" />
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="form.difficulty" style="width: 100%">
            <el-option v-for="option in difficultyOptions" :key="option.value" :label="option.label"
                       :value="dictValue(option)" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" disabled style="width: 100%">
            <el-option v-for="option in statusOptions" :key="option.value" :label="option.label"
                       :value="dictValue(option)" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用人数">
          <el-input v-model="form.servings" :min="0" type="number" />
        </el-form-item>
        <el-form-item label="准备时间(分)">
          <el-input v-model="form.prepTimeMinutes" :min="0" type="number" />
        </el-form-item>
        <el-form-item label="烹饪时间(分)">
          <el-input v-model="form.cookTimeMinutes" :min="0" type="number" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" :rows="3" type="textarea" />
        </el-form-item>
        <el-form-item label="封面图片">
          <ImageUpload v-model="form.coverUrl" :disabled="readonly" />
        </el-form-item>
        <el-form-item label="烹饪提示">
          <el-input v-model="form.tips" :rows="3" type="textarea" />
        </el-form-item>
      </el-form>
    </el-col>

    <el-col :span="12">
      <StepEditor :form="form" :editing="editing" :readonly="readonly" />
    </el-col>
  </el-row>
</template>
