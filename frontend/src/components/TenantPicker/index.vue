<script setup lang="ts">
// 租户选择器：左侧面板，替代单层 el-tree。
// 超管显示「全部」置顶项，租户用户仅自身；支持搜索、选中态、数量徽标。
import { computed, ref } from 'vue'
import { Search, OfficeBuilding, Grid } from '@element-plus/icons-vue'
import type { TenantOption } from '@/api/modules'

const props = withDefaults(defineProps<{
  tenants: TenantOption[]
  modelValue: string
  allValue?: string
  allLabel?: string
  showAll?: boolean
  loading?: boolean
}>(), {
  allValue: '__ALL__',
  allLabel: '全部',
  showAll: true,
  loading: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
}>()

const keyword = ref('')
const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return props.tenants
  return props.tenants.filter(t =>
    t.tenantName?.toLowerCase().includes(kw)
    || (t.tenantCode ?? '').toLowerCase().includes(kw),
  )
})

function select(id: string) {
  if (id === props.modelValue) return
  emit('update:modelValue', id)
  emit('change', id)
}
</script>

<template>
  <aside class="tp">
    <div class="tp__head">
      <span class="tp__title">租户</span>
      <span class="tp__count">{{ tenants.length }}</span>
    </div>

    <div class="tp__search">
      <el-input v-model="keyword" placeholder="搜索租户" clearable size="small">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
    </div>

    <div v-loading="loading" class="tp__list">
      <button
        v-if="showAll"
        type="button"
        class="tp__item"
        :class="{ 'is-active': modelValue === allValue }"
        @click="select(allValue)"
      >
        <span class="tp__icon"><el-icon><Grid /></el-icon></span>
        <span class="tp__body">
          <span class="tp__name">{{ allLabel }}</span>
        </span>
      </button>

      <button
        v-for="tenant in filtered"
        :key="tenant.id"
        type="button"
        class="tp__item"
        :class="{ 'is-active': modelValue === tenant.id }"
        @click="select(tenant.id)"
      >
        <span class="tp__icon"><el-icon><OfficeBuilding /></el-icon></span>
        <span class="tp__body">
          <span class="tp__name">{{ tenant.tenantName }}</span>
          <span class="tp__sub">{{ tenant.tenantCode }}</span>
        </span>
      </button>

      <div v-if="!filtered.length && !loading" class="tp__empty">无匹配租户</div>
    </div>
  </aside>
</template>

<style scoped>
.tp {
  display: flex;
  flex-direction: column;
  width: 224px;
  flex: 0 0 224px;
  min-height: 0;
  padding: 14px 10px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--surface);
  box-shadow: var(--shadow-1);
}

.tp__head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 6px;
}

.tp__title {
  font-size: var(--fs-md);
  font-weight: 600;
  color: var(--text-1);
}

.tp__count {
  margin-left: auto;
  min-width: 20px;
  padding: 1px 7px;
  border-radius: var(--radius-pill);
  background: var(--surface-subtle);
  color: var(--text-3);
  font-size: var(--fs-2xs);
  text-align: center;
}

.tp__search {
  margin: 12px 0 10px;
}

.tp__list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 4px;
  min-height: 0;
  overflow: auto;
  padding-right: 2px;
}

.tp__item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 9px 10px;
  border: 1px solid transparent;
  border-radius: var(--radius-control);
  background: transparent;
  color: var(--text-2);
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease), color var(--dur-fast) var(--ease), border-color var(--dur-fast) var(--ease);
}

.tp__item:hover {
  background: var(--surface-hover);
  color: var(--text-1);
}

.tp__item.is-active {
  border-color: var(--border-active);
  background: var(--primary-soft);
  color: var(--primary);
}

.tp__item.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 22%;
  bottom: 22%;
  width: 3px;
  border-radius: var(--radius-pill);
  background: var(--primary);
}

.tp__icon {
  display: grid;
  flex: 0 0 30px;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: var(--radius-sm);
  background: var(--surface-subtle);
  color: var(--text-3);
  font-size: var(--fs-lg);
}

.tp__item.is-active .tp__icon {
  background: var(--primary-soft);
  color: var(--primary);
}

.tp__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.tp__name {
  overflow: hidden;
  font-size: var(--fs-md);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tp__sub {
  overflow: hidden;
  color: var(--text-3);
  font-family: var(--font-mono);
  font-size: var(--fs-2xs);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tp__empty {
  padding: 24px 0;
  color: var(--text-3);
  font-size: var(--fs-sm);
  text-align: center;
}

/* 窄屏：左侧固定竖栏转为顶部横向滚动条，避免挤压右侧表格区 */
@media (max-width: 900px) {
  .tp {
    width: 100%;
    flex: 0 0 auto;
    padding: 10px 10px 8px;
  }

  .tp__head {
    padding: 0 2px;
  }

  .tp__search {
    margin: 8px 0;
  }

  .tp__list {
    flex: 0 0 auto;
    flex-direction: row;
    align-items: stretch;
    gap: 8px;
    padding: 0 0 4px;
    overflow-x: auto;
    overflow-y: hidden;
    -webkit-overflow-scrolling: touch;
  }

  .tp__item {
    flex: 0 0 auto;
    width: auto;
    min-width: 116px;
    padding: 8px 10px;
  }

  .tp__item.is-active::before {
    top: auto;
    bottom: 0;
    left: 12%;
    right: 12%;
    width: auto;
    height: 3px;
  }

  .tp__sub {
    display: none;
  }
}
</style>
