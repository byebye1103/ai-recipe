<script setup lang="ts">
// 用户表单内容：只描述字段，页面壳、数据加载与提交由 Form/index.vue 负责
import { onMounted, ref } from 'vue'
import ImageUpload from '@/components/ImageUpload/index.vue'
import { roleList, tenantList, type RoleOption, type TenantOption } from '@/api/modules'
import { useAuthStore } from '@/stores/auth'
import type { DictOption } from '@/types/api'
import { dictValue } from '@/utils/dict'
import type { UserRow } from '../model'

defineOptions({ name: 'UserForm' })

defineProps<{
  form: UserRow
  errors: Record<string, string>
  editing: boolean
  statusOptions: DictOption[]
  readonly?: boolean
}>()

const auth = useAuthStore()
// 租户归属与角色绑定由后端按身份下发：平台超管可选租户；角色列表按数据权限返回
const tenantOptions = ref<TenantOption[]>([])
const roleOptions = ref<RoleOption[]>([])
onMounted(async () => {
  const tasks: Promise<unknown>[] = []
  if (auth.isPlatformAdmin) {
    tasks.push(tenantList().then((list) => { tenantOptions.value = list }).catch(() => { tenantOptions.value = [] }))
  }
  tasks.push(roleList().then((list) => { roleOptions.value = list }).catch(() => { roleOptions.value = [] }))
  await Promise.all(tasks)
})
</script>

<template>
  <el-form :model="form" label-width="100px" :disabled="readonly">
   <div class="form-grid">
    <el-form-item v-if="!editing" label="用户名" required :error="errors.username">
      <el-input v-model="form.username" placeholder="登录用户名" />
    </el-form-item>
    <el-form-item v-if="!editing" label="密码" required :error="errors.password">
      <el-input v-model="form.password" type="password" show-password />
    </el-form-item>
    <el-form-item v-if="auth.isPlatformAdmin" label="归属租户">
      <el-select v-model="form.tenantId" placeholder="默认租户" clearable style="width: 100%">
        <el-option v-for="tenant in tenantOptions" :key="tenant.id" :label="tenant.tenantName"
                   :value="tenant.id" />
      </el-select>
    </el-form-item>
    <el-form-item label="角色">
      <el-select v-model="form.roleIds" multiple placeholder="选择角色" clearable style="width: 100%">
        <el-option v-for="role in roleOptions" :key="role.id" :label="role.roleName" :value="role.id" />
      </el-select>
    </el-form-item>
    <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
    <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
    <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
    <el-form-item label="状态">
      <el-select v-model="form.status" style="width: 100%">
        <el-option v-for="option in statusOptions" :key="option.value" :label="option.label"
                   :value="dictValue(option)" />
      </el-select>
    </el-form-item>
    <el-form-item label="头像"><ImageUpload v-model="form.avatarUrl" :disabled="readonly" /></el-form-item>
   </div>
  </el-form>
</template>
