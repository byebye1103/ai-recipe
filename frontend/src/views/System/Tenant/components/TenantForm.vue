<script setup lang="ts">
// 租户表单内容：只描述字段，页面壳、数据加载与提交由 Form/index.vue 负责
import type { DictOption } from '@/types/api'
import { dictValue } from '@/utils/dict'
import type { TenantRow } from '../model'

defineOptions({ name: 'TenantForm' })

defineProps<{
  form: TenantRow
  errors: Record<string, string>
  editing: boolean
  statusOptions: DictOption[]
  readonly?: boolean
}>()
</script>

<template>
  <el-form :model="form" label-width="100px" :disabled="readonly">
    <div class="form-grid">
      <el-form-item label="租户名称" required :error="errors.tenantName">
        <el-input v-model="form.tenantName" placeholder="租户展示名称" />
      </el-form-item>
      <el-form-item v-if="!editing" label="租户编码" required :error="errors.tenantCode">
        <el-input v-model="form.tenantCode" placeholder="全局唯一编码，如 acme" />
      </el-form-item>
      <el-form-item label="联系人"><el-input v-model="form.contactPerson" /></el-form-item>
      <el-form-item label="联系电话"><el-input v-model="form.contactPhone" /></el-form-item>
      <el-form-item label="邀请码">
        <el-input v-model="form.inviteCode" placeholder="注册时填写以加入本租户" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" style="width: 100%">
          <el-option v-for="option in statusOptions" :key="option.value" :label="option.label"
                     :value="dictValue(option)" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="租户用途说明" />
      </el-form-item>
    </div>
  </el-form>
</template>
