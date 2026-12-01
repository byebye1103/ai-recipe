<script setup lang="ts">
import { computed } from 'vue'
import { resolveImageUrl } from '@/utils/image'

const props = defineProps<{ token?: string | null; alt?: string }>()
const src = computed(() => resolveImageUrl(props.token))
</script>

<template>
  <el-image v-if="src" v-bind="$attrs" :src="src" :alt="props.alt ?? '图片'" fit="cover">
    <template #error><span class="cell-text">—</span></template>
  </el-image>
  <span v-else class="cell-text">—</span>
</template>
