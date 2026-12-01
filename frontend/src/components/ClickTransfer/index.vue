<script setup lang="ts">
/**
 * 点击穿梭选择器：左栏点击直接选入右栏，右栏点击退回左栏。
 * 通用数据驱动，不绑定任何业务模块；主题跟随 Element Plus token。
 */
import { computed, ref } from 'vue'

defineOptions({ name: 'ClickTransfer' })

const props = withDefaults(defineProps<{
  data: { key: string; label: string }[]
  modelValue: string[]
  titles?: [string, string]
  placeholder?: string
  /** 面板内容区高度（px） */
  height?: number
}>(), {
  titles: () => ['可选', '已选'],
  placeholder: '搜索',
  height: 360,
})

const emit = defineEmits<{ 'update:modelValue': [string[]] }>()

const leftKeyword = ref('')
const rightKeyword = ref('')

const selectedSet = computed(() => new Set(props.modelValue))

function match(keyword: string, label: string) {
  return label.toLowerCase().includes(keyword.trim().toLowerCase())
}

const leftList = computed(() =>
  props.data.filter(item => !selectedSet.value.has(item.key) && match(leftKeyword.value, item.label)),
)
const rightList = computed(() =>
  props.data.filter(item => selectedSet.value.has(item.key) && match(rightKeyword.value, item.label)),
)

function select(key: string) {
  emit('update:modelValue', [...props.modelValue, key])
}

function remove(key: string) {
  emit('update:modelValue', props.modelValue.filter(k => k !== key))
}
</script>

<template>
  <div class="click-transfer">
    <section class="click-transfer__panel">
      <header class="click-transfer__head">
        <span>{{ titles[0] }}</span>
        <span class="click-transfer__count">{{ leftList.length }}</span>
      </header>
      <el-input v-model="leftKeyword" :placeholder="placeholder" clearable prefix-icon="Search" />
      <ul class="click-transfer__list" :style="{ height: `${height}px` }">
        <li v-for="item in leftList" :key="item.key" class="click-transfer__item" @click="select(item.key)">
          {{ item.label }}
        </li>
        <li v-if="!leftList.length" class="click-transfer__empty">无匹配项</li>
      </ul>
    </section>

    <section class="click-transfer__panel">
      <header class="click-transfer__head">
        <span>{{ titles[1] }}</span>
        <span class="click-transfer__count">{{ rightList.length }}</span>
      </header>
      <el-input v-model="rightKeyword" :placeholder="placeholder" clearable prefix-icon="Search" />
      <ul class="click-transfer__list" :style="{ height: `${height}px` }">
        <li v-for="item in rightList" :key="item.key" class="click-transfer__item" @click="remove(item.key)">
          {{ item.label }}
        </li>
        <li v-if="!rightList.length" class="click-transfer__empty">暂无已选项</li>
      </ul>
    </section>
  </div>
</template>

<style scoped>
.click-transfer {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.click-transfer__panel {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.click-transfer__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 2px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.click-transfer__count {
  font-weight: 400;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.click-transfer__list {
  margin: 0;
  padding: 4px;
  list-style: none;
  overflow: auto;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: var(--el-border-radius-base);
  background: var(--el-fill-color-blank);
}

.click-transfer__item {
  padding: 7px 10px;
  border-radius: var(--el-border-radius-small);
  font-size: 13px;
  color: var(--el-text-color-regular);
  cursor: pointer;
  transition: background-color 0.15s;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.click-transfer__item:hover {
  background: var(--el-fill-color-light);
  color: var(--el-color-primary);
}

.click-transfer__empty {
  padding: 20px 0;
  text-align: center;
  font-size: 13px;
  color: var(--el-text-color-placeholder);
}
</style>
