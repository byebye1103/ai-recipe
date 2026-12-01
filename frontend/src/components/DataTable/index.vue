<script setup lang="ts">
/**
 * 企业列表页通用表格：基于 Element Plus 的 el-table + el-pagination。
 * 列由页面在默认插槽中直接用 el-table-column 声明，单元格按需自定义。
 */
import { onBeforeUnmount, onMounted, ref } from 'vue'

defineOptions({ name: 'DataTable' })

/** 表格区高度随剩余空间变化，交给 el-table 自身处理纵向滚动 */
const tableWrap = ref<HTMLElement | null>(null)
const tableHeight = ref<number | undefined>(undefined)
let observer: ResizeObserver | undefined

function syncHeight() {
  if (!tableWrap.value) return
  tableHeight.value = Math.max(120, Math.floor(tableWrap.value.clientHeight))
}

onMounted(() => {
  if (!tableWrap.value) return
  observer = new ResizeObserver(syncHeight)
  observer.observe(tableWrap.value)
  syncHeight()
})

onBeforeUnmount(() => observer?.disconnect())

const props = withDefaults(defineProps<{
  data: Record<string, any>[]
  loading?: boolean
  total?: number
  current?: number
  pageSize?: number
  pageSizes?: number[]
  rowKey?: string
  showIndex?: boolean
  emptyText?: string
  columns?: Array<{ prop: string; label: string; width?: number }>
}>(), {
  loading: false,
  total: 0,
  current: 1,
  pageSize: 10,
  pageSizes: () => [10, 20, 50],
  rowKey: 'id',
  showIndex: true,
  emptyText: '暂无记录',
  columns: undefined,
})

const emit = defineEmits<{
  'update:current': [value: number]
  'update:pageSize': [value: number]
}>()

function indexMethod(index: number): number {
  return (props.current - 1) * props.pageSize + index + 1
}
</script>

<template>
  <div class="data-table-block">
    <div ref="tableWrap" class="data-table-block__table">
      <el-table
        :data="data"
        v-loading="loading"
        :row-key="rowKey"
        :empty-text="emptyText"
        :height="tableHeight"
        style="width: 100%"
      >
      <el-table-column v-if="showIndex" type="index" :index="indexMethod" width="52" />
      <template v-if="columns?.length">
        <el-table-column
          v-for="column in columns"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :width="column.width"
        >
          <template v-if="$slots[`cell-${column.prop}`]" #default="scope">
            <slot :name="`cell-${column.prop}`" v-bind="scope" />
          </template>
        </el-table-column>
      </template>
        <slot v-else />
      </el-table>
    </div>

    <el-pagination
      background
      layout="total, sizes, prev, pager, next"
      :current-page="current"
      :page-size="pageSize"
      :page-sizes="pageSizes"
      :total="total"
      @current-change="emit('update:current', $event)"
      @size-change="emit('update:pageSize', $event)"
    />
  </div>
</template>
