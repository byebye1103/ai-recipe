<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import PageShell from '@/components/PageShell/index.vue'
import { tenantSetting, updateInviteCode } from '@/api/modules'
import { useToast } from '@/composables/useToast'

defineOptions({ name: 'TenantSetting' })

const toast = useToast()
const loading = ref(false)
const saving = ref(false)
const form = reactive({
  id: '',
  tenantName: '',
  tenantCode: '',
  inviteCode: '',
})

onMounted(async () => {
  loading.value = true
  try {
    const data = await tenantSetting()
    form.id = data.id
    form.tenantName = data.tenantName
    form.tenantCode = data.tenantCode
    form.inviteCode = data.inviteCode ?? ''
  } finally {
    loading.value = false
  }
})

async function save() {
  saving.value = true
  try {
    await updateInviteCode(form.inviteCode.trim())
    toast.success('邀请码已保存')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PageShell title="租户设置">
    <el-form v-loading="loading" label-width="100px" class="tenant-setting">
      <el-form-item label="租户名称">
        <el-input :model-value="form.tenantName" disabled />
      </el-form-item>
      <el-form-item label="租户编码">
        <el-input :model-value="form.tenantCode" disabled />
      </el-form-item>
      <el-form-item label="邀请码">
        <el-input v-model="form.inviteCode" placeholder="注册时填写此码加入本租户" clearable />
      </el-form-item>
      <el-form-item>
        <el-button v-permission="'system:tenant:invite'" type="primary" :loading="saving" @click="save">保存</el-button>
      </el-form-item>
    </el-form>
  </PageShell>
</template>

<style scoped>
.tenant-setting {
  max-width: 520px;
  padding: 24px;
  border: 1px solid var(--line-strong);
  border-radius: 10px;
  background: var(--surface-1);
}
</style>
