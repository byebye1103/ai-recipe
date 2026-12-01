<script setup lang="ts">
/**
 * 全局弹窗外壳：统一标题区、内容滚动、底部操作区与关闭行为。
 * 业务页面只需提供内容插槽，并通过 confirm / cancel 事件接入自身逻辑。
 */
import { computed } from 'vue'

defineOptions({ name: 'BaseDialog' })

const props = withDefaults(defineProps<{
  modelValue: boolean
  title: string
  /** 统一宽度档位，由全局样式定义；不要在各页面写裸 px */
  size?: 'sm' | 'md' | 'lg' | 'xl'
  confirmText?: string
  cancelText?: string
  submitting?: boolean
  /** 隐藏默认底部按钮，由调用方通过 footer 插槽自定义 */
  hideDefaultFooter?: boolean
}>(), {
  size: 'md',
  confirmText: '确定',
  cancelText: '取消',
  submitting: false,
  hideDefaultFooter: false,
})

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  confirm: []
  cancel: []
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value),
})

function close() {
  visible.value = false
  emit('cancel')
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :class="['base-dialog', `base-dialog--${size}`]"
    :title="title"
    :close-on-click-modal="false"
    :close-on-press-escape="true"
    destroy-on-close
  >
    <slot />

    <template #footer>
      <slot name="footer">
        <template v-if="!hideDefaultFooter">
          <el-button :disabled="submitting" @click="close">{{ cancelText }}</el-button>
          <el-button type="primary" :loading="submitting" @click="emit('confirm')">
            {{ confirmText }}
          </el-button>
        </template>
      </slot>
    </template>
  </el-dialog>
</template>

<style scoped>
/* 高度封顶规则在全局 element-plus.css（.el-dialog.base-dialog），避免 Teleport 下 scoped 不生效 */
.base-dialog :deep(.el-dialog__header) {
  margin-right: 0;
  padding: 14px var(--space-5);
  border-bottom: 1px solid var(--line);
}

.base-dialog :deep(.el-dialog__title) {
  font-size: var(--fs-lg);
  font-weight: 600;
  color: var(--text-1);
}

.base-dialog :deep(.el-dialog__headerbtn) {
  top: 8px;
  right: 8px;
}

.base-dialog :deep(.el-dialog__body) {
  padding: var(--space-4) var(--space-5);
}

.base-dialog :deep(.el-dialog__footer) {
  padding: var(--space-3) var(--space-5);
  border-top: 1px solid var(--line);
}
</style>
