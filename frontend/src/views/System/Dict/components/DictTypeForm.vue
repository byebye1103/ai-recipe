<script setup lang="ts">
// 字典类型表单：一个字典名 + 类型标识，下面由字典项维护多组 key/value
import type { DictOption, DictTypeRow } from '@/types/api'
import { dictValue } from '@/utils/dict'

defineOptions({ name: 'DictTypeForm' })

defineProps<{
  form: DictTypeRow
  errors: Record<string, string>
  statusOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-form :model="form" label-width="100px" :disabled="readonly">
   <div class="form-grid">
    <el-form-item label="字典名称" required :error="errors.dictName">
      <el-input v-model="form.dictName" placeholder="如 用户状态" />
    </el-form-item>
    <el-form-item label="类型标识" required :error="errors.dictType">
      <el-input v-model="form.dictType" placeholder="如 USER_STATUS" />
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
    <el-form-item label="备注" class="form-grid__full">
      <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="可选，说明该字典的用途" />
    </el-form-item>
   </div>
  </el-form>
</template>
