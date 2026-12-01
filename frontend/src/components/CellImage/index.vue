<script setup lang="ts">
import { computed } from 'vue'
import { resolveImageUrl } from '@/utils/image'

const props = defineProps<{ value: unknown }>()
const src = computed(() => resolveImageUrl(props.value ? String(props.value) : ''))
</script>

<template>
  <el-image v-if="src" :src="src" fit="cover" class="cell-image">
    <template #error><span class="cell-text">—</span></template>
  </el-image>
  <span v-else class="cell-text">—</span>
</template>
