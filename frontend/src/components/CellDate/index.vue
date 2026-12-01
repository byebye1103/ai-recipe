<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ value: unknown }>()

const formatted = computed(() => {
  if (!props.value) return '—'
  const raw = String(props.value)
  const date = new Date(raw.includes('T') ? raw : raw.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? raw : date.toLocaleString('zh-CN', { hour12: false })
})
</script>

<template>
  <el-text class="cell-mono">{{ formatted }}</el-text>
</template>
