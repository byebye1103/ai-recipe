<script setup lang="ts">
// 字典项表单内容：只描述字段，页面壳、数据加载与提交由 Form/index.vue 负责
import type { DictOption, DictTypeRow } from '@/types/api'
import { dictValue } from '@/utils/dict'
import { tagTypeOptions, type DictRow } from '../model'

defineOptions({ name: 'DictForm' })

defineProps<{
  form: DictRow
  errors: Record<string, string>
  typeOptions: DictTypeRow[]
  statusOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-form :model="form" label-width="100px" :disabled="readonly">
   <div class="form-grid">
    <el-form-item label="所属字典" required :error="errors.dictType">
      <el-select v-model="form.dictType" filterable placeholder="选择字典类型" style="width: 100%">
        <el-option v-for="type in typeOptions" :key="type.dictType" :label="type.dictName"
                   :value="type.dictType" />
      </el-select>
    </el-form-item>
    <el-form-item label="字典编码" required :error="errors.dictCode">
      <el-input v-model="form.dictCode" placeholder="类型内唯一，如 1" />
    </el-form-item>
    <el-form-item label="展示文案" required :error="errors.dictLabel">
      <el-input v-model="form.dictLabel" />
    </el-form-item>
    <el-form-item label="业务值" required :error="errors.dictValue">
      <el-input v-model="form.dictValue" />
    </el-form-item>
    <el-form-item label="标签类型">
      <el-select v-model="form.tagType" style="width: 100%">
        <el-option v-for="option in tagTypeOptions" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
    </el-form-item>
    <el-form-item label="排序号">
      <el-input v-model="form.sortNo" type="number" :min="0" />
    </el-form-item>
    <el-form-item label="状态">
      <el-select v-model="form.status" style="width: 100%">
        <el-option v-for="option in statusOptions" :key="option.value" :label="option.label"
                   :value="dictValue(option)" />
      </el-select>
    </el-form-item>
   </div>
  </el-form>
</template>
