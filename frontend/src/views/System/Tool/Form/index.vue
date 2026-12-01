<script setup lang="ts">
// 工具 新增 / 编辑页：新增走 POST /tool，编辑从 /tool/list 定位记录后 PUT
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/api/request'
import type { ApiResult } from '@/types/api'
import FormPageShell from '@/components/FormPageShell/index.vue'
import { useToast } from '@/composables/useToast'
import { useDictOptions } from '@/composables/useDictOptions'
import type { ToolRow } from '@/api/modules'
import type { ToolFormData } from '../model'
import { dictValue } from '@/utils/dict'

defineOptions({ name: 'ToolFormPage' })

const route = useRoute()
const router = useRouter()
const toast = useToast()
const dict = useDictOptions(['COMMON_STATUS'])

const id = computed(() => {
  const value = route.params.id
  return value ? String(value) : null
})
const editing = computed(() => id.value !== null)
const readonly = computed(() => route.meta.readonly === true)
const loading = ref(false)
const submitting = ref(false)

const form = reactive<ToolFormData>({
  code: '',
  name: '',
  description: '',
  toolType: 'http',
  endpoint: '',
  configJson: '',
  sortNo: 10,
  status: 1,
  requireConfirm: 0,
})

const toolTypeOptions = [
  { value: 'builtin', label: '内置（后端实现，无需端点）' },
  { value: 'http', label: 'HTTP 接口' },
  { value: 'mcp', label: 'MCP 服务' },
]

const configPlaceholder = computed(() => form.toolType === 'http'
  ? '必须包含参数 Schema，如 {"paramsSchema":{"type":"object","properties":{...}}}'
  : '预留 JSON 配置（MCP 服务接入后启用）')

async function load() {
  if (!id.value) return
  loading.value = true
  try {
    const response = await request.get<ApiResult<ToolRow[]>>('/tool/list')
    const current = (response.data.data ?? []).find((item) => item.id === id.value)
    if (!current) {
      toast.warning('工具不存在或已被删除')
      await back()
      return
    }
    Object.assign(form, {
      code: current.code,
      name: current.name,
      description: current.description || '',
      toolType: current.toolType || 'http',
      endpoint: current.endpoint || '',
      configJson: current.configJson || '',
      sortNo: current.sortNo,
      status: current.status,
      requireConfirm: current.requireConfirm ?? 0,
    })
  } finally {
    loading.value = false
  }
}

async function back() {
  await router.push('/system/tool')
}

async function submit() {
  if (readonly.value) return
  if (!form.name.trim() || !form.code.trim()) {
    toast.warning('工具名称与编码不能为空')
    return
  }
  if (form.toolType !== 'builtin' && !form.endpoint.trim()) {
    toast.warning('HTTP / MCP 工具必须填写调用端点')
    return
  }
  if (form.toolType === 'http' && !form.configJson.trim()) {
    toast.warning('HTTP 工具必须填写扩展配置中的参数 Schema（paramsSchema）')
    return
  }
  if (form.configJson.trim()) {
    try {
      const config = JSON.parse(form.configJson)
      if (form.toolType === 'http' && (!config.paramsSchema || typeof config.paramsSchema !== 'object')) {
        toast.warning('HTTP 工具扩展配置必须包含 paramsSchema 对象')
        return
      }
    } catch {
      toast.warning('扩展配置必须是合法 JSON')
      return
    }
  }
  submitting.value = true
  try {
    const payload = { ...form, code: form.code.trim() }
    if (editing.value && id.value) {
      await request.put(`/tool/${id.value}`, payload)
    } else {
      await request.post('/tool', payload)
    }
    toast.success('工具已保存')
    await back()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <FormPageShell
    :title="readonly ? '工具详情' : editing ? '编辑工具' : '新增工具'"
    :subtitle="editing ? `记录 ID：${id}` : ''"
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <el-form label-width="110px" :disabled="readonly">
      <el-form-item label="工具名称" required>
        <el-input v-model="form.name" maxlength="64" placeholder="如：天气查询" />
      </el-form-item>
      <el-form-item label="工具编码" :required="!editing">
        <el-input v-model="form.code" maxlength="64" :disabled="editing" placeholder="全局唯一，如 weather_query" />
      </el-form-item>
      <el-form-item label="工具描述">
        <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500"
                  placeholder="供 AI 选择工具时参考，说明用途与参数" />
      </el-form-item>
      <el-form-item label="工具类型">
        <el-radio-group v-model="form.toolType">
          <el-radio v-for="option in toolTypeOptions" :key="option.value" :value="option.value">
            {{ option.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="form.toolType !== 'builtin'" label="调用端点" required>
        <el-input v-model="form.endpoint" maxlength="512" placeholder="http 完整 URL 或 MCP 服务地址" />
      </el-form-item>
      <el-form-item v-if="form.toolType !== 'builtin'" label="扩展配置" :required="form.toolType === 'http'">
        <el-input v-model="form.configJson" type="textarea" :rows="6" :placeholder="configPlaceholder" />
        <div v-if="form.toolType === 'http'" class="form-hint">参数 Schema 决定模型生成调用参数的结构；鉴权、超时等配置后续按需扩展</div>
      </el-form-item>
      <el-form-item v-else label="扩展配置">
        <el-input :model-value="'由后端 @Tool 注解自动生成，无需配置'" disabled />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sortNo" :min="0" />
      </el-form-item>
      <el-form-item label="状态">
        <el-radio-group v-model="form.status">
          <el-radio v-for="option in dict.optionsOf('COMMON_STATUS')" :key="option.value"
                    :value="dictValue(option)">
            {{ option.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="二次确认">
        <el-switch v-model="form.requireConfirm" :active-value="1" :inactive-value="0" />
        <div class="form-hint">开启后，模型调用该工具时先中断，用户批准/拒绝后才真正执行（内置/HTTP/MCP 均适用）</div>
      </el-form-item>
    </el-form>
  </FormPageShell>
</template>

<style scoped>
.form-hint {
  font-size: 12px;
  color: var(--text-tertiary, #909399);
  line-height: 1.5;
  margin-top: 4px;
}
</style>
