<script setup lang="ts">
import { computed, ref } from 'vue'

type InterruptLike = {
  id?: string
  name?: string
  message?: string
  reason?: string
  toolCallId?: string
  arguments?: unknown
  description?: string
}

const props = defineProps<{
  event: { name: string; value: unknown }
  resolve: (response: unknown) => void
}>()

const busy = ref(false)
const editedArgs = ref('')

/** event.value 可能是单个 interrupt、数组，或 {interrupts:[]}；统一取第一个 */
const current = computed<InterruptLike | null>(() => {
  const raw = props.event?.value
  if (Array.isArray(raw)) return (raw[0] as InterruptLike) ?? null
  if (raw && typeof raw === 'object') {
    const obj = raw as Record<string, unknown>
    if (Array.isArray(obj.interrupts)) return (obj.interrupts[0] as InterruptLike) ?? null
    if (typeof obj.message === 'string' || typeof obj.toolCallId === 'string' || typeof obj.name === 'string') {
      return obj as InterruptLike
    }
  }
  return null
})

const detail = computed(() => ({
  name: current.value?.name || current.value?.toolCallId || props.event?.name || '工具',
  message: current.value?.message || current.value?.description || 'AI 请求执行一个工具，是否允许？',
  arguments: current.value?.arguments == null ? '' : String(current.value.arguments),
}))

function approve() {
  if (busy.value) return
  busy.value = true
  try {
    props.resolve({ approved: true, arguments: editedArgs.value || detail.value.arguments })
  } finally {
    busy.value = false
  }
}

function reject() {
  if (busy.value) return
  busy.value = true
  try {
    props.resolve({ approved: false })
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="tool-approval">
    <div class="tool-approval__head">
      <span class="tool-approval__badge">需要确认</span>
      <strong>{{ detail.name }}</strong>
    </div>
    <p class="tool-approval__desc">{{ detail.message }}</p>
    <pre v-if="detail.arguments" class="tool-approval__args">{{ detail.arguments }}</pre>
    <label class="tool-approval__edit">
      <span>修改参数（可选）</span>
      <textarea v-model="editedArgs" rows="3" :placeholder="detail.arguments" />
    </label>
    <div class="tool-approval__actions">
      <el-button @click="reject" :disabled="busy">拒绝</el-button>
      <el-button type="primary" @click="approve" :loading="busy">批准并执行</el-button>
    </div>
  </div>
</template>

<style scoped>
.tool-approval {
  border: 1px solid var(--el-border-color);
  border-radius: 10px;
  padding: 14px 16px;
  background: var(--el-bg-color);
  max-width: 520px;
}
.tool-approval__head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.tool-approval__badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
  background: var(--el-color-warning-light-9);
  color: var(--el-color-warning);
}
.tool-approval__desc {
  margin: 0 0 10px;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}
.tool-approval__args {
  margin: 0 0 10px;
  padding: 8px 10px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 160px;
  overflow: auto;
}
.tool-approval__edit {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-bottom: 12px;
}
.tool-approval__edit textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  padding: 8px;
  font: inherit;
  resize: vertical;
  background: var(--el-fill-color-blank);
  color: var(--el-text-color-primary);
}
.tool-approval__actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
