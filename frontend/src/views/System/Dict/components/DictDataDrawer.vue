<script setup lang="ts">
// 字典数据抽屉：点击字典类型列时快速预览该字典下全部 key/value（对齐若依 detail 抽屉）
import { computed, ref, watch } from 'vue'
import { dictTypeItems } from '@/api/modules'
import { useDictOptions } from '@/composables/useDictOptions'
import { dictValue } from '@/utils/dict'
import type { DictTypeRow, Row } from '@/types/api'

defineOptions({ name: 'DictDataDrawer' })

const props = defineProps<{ row: DictTypeRow | null; visible: boolean }>()

const emit = defineEmits<{ 'update:visible': [value: boolean] }>()

const dict = useDictOptions(['COMMON_STATUS'])
const items = ref<Row[]>([])
const loading = ref(false)

const normalCount = computed(() => items.value.filter((item) => String(item.status) === '1').length)
const disabledCount = computed(() => items.value.length - normalCount.value)

watch(
  () => props.visible,
  (visible) => {
    if (!visible || !props.row?.id) return
    loading.value = true
    items.value = []
    dictTypeItems(String(props.row.id))
      .then((list) => {
        items.value = list
      })
      .finally(() => {
        loading.value = false
      })
  },
)

function close() {
  emit('update:visible', false)
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    direction="rtl"
    size="700px"
    append-to-body
    @update:model-value="emit('update:visible', $event)"
  >
    <template #header>
      <div class="dict-drawer__head">
        <span class="dict-drawer__name">{{ row?.dictName }}</span>
        <span class="dict-drawer__type">{{ row?.dictType }}</span>
      </div>
    </template>

    <div v-loading="loading" class="dict-drawer__body">
      <template v-if="items.length">
        <div class="dict-drawer__stats">
          <div class="dict-drawer__stat">
            <span class="dict-drawer__stat-num">{{ items.length }}</span>
            <span class="dict-drawer__stat-label">共计条目</span>
          </div>
          <div class="dict-drawer__stat">
            <span class="dict-drawer__stat-num is-success">{{ normalCount }}</span>
            <span class="dict-drawer__stat-label">正常</span>
          </div>
          <div v-if="disabledCount > 0" class="dict-drawer__stat">
            <span class="dict-drawer__stat-num is-danger">{{ disabledCount }}</span>
            <span class="dict-drawer__stat-label">停用</span>
          </div>
        </div>

        <div v-for="item in items" :key="item.id" class="dict-drawer__item">
          <div class="dict-drawer__cell">
            <div class="dict-drawer__key">编码</div>
            <div class="dict-drawer__val">{{ item.dictCode }}</div>
          </div>
          <div class="dict-drawer__cell">
            <div class="dict-drawer__key">标签</div>
            <div class="dict-drawer__val">
              <el-tag v-if="item.tagType && item.tagType !== 'info'" :type="item.tagType" size="small">
                {{ item.dictLabel }}
              </el-tag>
              <span v-else>{{ item.dictLabel }}</span>
            </div>
          </div>
          <div class="dict-drawer__cell">
            <div class="dict-drawer__key">键值</div>
            <div class="dict-drawer__val">{{ item.dictValue }}</div>
          </div>
          <div class="dict-drawer__cell">
            <div class="dict-drawer__key">状态</div>
            <div class="dict-drawer__val">
              <el-tag :type="dict.tagOf('COMMON_STATUS', item.status)" size="small">
                {{ dict.labelOf('COMMON_STATUS', item.status) }}
              </el-tag>
            </div>
          </div>
        </div>
      </template>

      <el-empty v-else-if="!loading" :image-size="60" description="暂无字典数据" />
    </div>

    <template #footer>
      <el-button @click="close">关闭</el-button>
    </template>
  </el-drawer>
</template>

<style scoped>
.dict-drawer__head {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
}

.dict-drawer__name {
  color: var(--text-1);
  font-size: var(--fs-lg);
  font-weight: 600;
}

.dict-drawer__type {
  color: var(--text-4);
  font-family: var(--font-mono);
  font-size: var(--fs-sm);
}

.dict-drawer__stats {
  display: grid;
  gap: var(--space-3);
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  margin-bottom: var(--space-4);
}

.dict-drawer__stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background: var(--bg-subtle);
  padding: var(--space-3);
}

.dict-drawer__stat-num {
  color: var(--text-1);
  font-size: var(--fs-2xl);
  font-weight: 700;
}

.dict-drawer__stat-num.is-success {
  color: var(--success);
}

.dict-drawer__stat-num.is-danger {
  color: var(--danger);
}

.dict-drawer__stat-label {
  color: var(--text-4);
  font-size: var(--fs-xs);
}

.dict-drawer__item {
  display: grid;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  margin-bottom: var(--space-2);
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.dict-drawer__cell {
  display: grid;
  border-right: 1px solid var(--line);
  grid-template-columns: 44px minmax(0, 1fr);
}

.dict-drawer__cell:last-child {
  border-right: 0;
}

.dict-drawer__key {
  display: flex;
  align-items: center;
  border-right: 1px solid var(--line);
  background: var(--bg-subtle);
  color: var(--text-4);
  padding: var(--space-2) var(--space-2);
  font-size: var(--fs-xs);
}

.dict-drawer__val {
  display: flex;
  align-items: center;
  color: var(--text-1);
  word-break: break-all;
  padding: var(--space-2);
  font-size: var(--fs-sm);
}
</style>
