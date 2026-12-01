<script setup lang="ts">
/**
 * 列表页视觉壳：标题区 / 筛选区 / 内容区，统一全站排版。
 * 只负责布局与样式，查询、分页等逻辑仍由页面与 composable 负责。
 */
defineOptions({ name: 'PageShell' })

withDefaults(defineProps<{
  title: string
  description?: string
}>(), {
  description: '',
})

defineEmits<{ search: [] }>()
</script>

<template>
  <div class="page-shell">
    <header class="page-shell__head">
      <div class="page-shell__title">
        <h2>{{ title }}</h2>
        <p v-if="description" class="page-shell__desc">{{ description }}</p>
      </div>
      <div class="page-shell__actions">
        <slot name="actions" />
      </div>
    </header>

    <div v-if="$slots.stats" class="page-shell__stats">
      <slot name="stats" />
    </div>

    <el-form
      v-if="$slots.filters || $slots['filter-actions']"
      class="page-shell__filters"
      inline
      @submit.prevent="$emit('search')"
    >
      <slot name="filters" />
      <div v-if="$slots['filter-actions']" class="page-shell__filter-actions">
        <slot name="filter-actions" />
      </div>
    </el-form>

    <div class="page-shell__content">
      <slot />
    </div>

    <div v-if="$slots.footer" class="page-shell__foot">
      <slot name="footer" />
    </div>
  </div>
</template>
