<script setup lang="ts">
// 角色表单内容：只描述字段，页面壳、数据加载与提交由 Form/index.vue 负责
import type { DictOption } from '@/types/api'
import { dictValue } from '@/utils/dict'
import type { RoleRow } from '../model'

defineOptions({ name: 'RoleForm' })

defineProps<{
  form: RoleRow
  errors: Record<string, string>
  editing: boolean
  statusOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-form :model="form" label-width="100px" :disabled="readonly">
    <div class="form-grid">
      <el-form-item label="角色名称" required :error="errors.roleName">
        <el-input v-model="form.roleName" placeholder="角色展示名称" />
      </el-form-item>
      <el-form-item v-if="!editing" label="角色编码" required :error="errors.roleCode">
        <el-input v-model="form.roleCode" placeholder="如 OPS_ADMIN，创建后不可修改" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sortNo as number" :min="0" :max="9999" style="width: 100%" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" style="width: 100%">
          <el-option v-for="option in statusOptions" :key="option.value" :label="option.label"
                     :value="dictValue(option)" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="角色用途说明" />
      </el-form-item>
    </div>
  </el-form>
</template>
