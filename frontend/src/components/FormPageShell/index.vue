<script setup lang="ts">
/**
 * 表单页视觉壳：详情 / 新增 / 编辑页共用。
 * 与 PageShell 保持一致的标题区，数据加载与提交由页面负责。
 */
import { ArrowLeft } from '@element-plus/icons-vue'

defineOptions({ name: 'FormPageShell' })

withDefaults(defineProps<{
  title: string
  subtitle?: string
  loading?: boolean
  /** 查看模式：底部只显示返回 */
  readonly?: boolean
  submitting?: boolean
  saveText?: string
  /** 双栏表单占满内容宽度 */
  wide?: boolean
}>(), {
  subtitle: '',
  loading: false,
  readonly: false,
  submitting: false,
  saveText: '保存',
  wide: false,
})

const emit = defineEmits<{
  back: []
  save: []
}>()
</script>

<template>
  <div class="page-shell form-page-shell">
    <header class="page-shell__head">
      <div class="page-shell__title">
        <el-button link class="form-page-shell__back" @click="emit('back')">
          <el-icon><ArrowLeft /></el-icon>返回
        </el-button>
        <h2>{{ title }}</h2>
        <p v-if="subtitle" class="page-shell__desc">{{ subtitle }}</p>
      </div>
    </header>

    <div
      v-loading="loading"
      class="form-page-shell__body"
      :class="{ 'is-wide': wide, 'is-split': Boolean($slots.aside) }"
    >
      <div class="form-page-shell__main"><slot /></div>
      <aside v-if="$slots.aside" class="form-page-shell__aside"><slot name="aside" /></aside>
    </div>

    <footer class="form-page-shell__foot">
      <el-button @click="emit('back')">{{ readonly ? '返回' : '取消' }}</el-button>
      <el-button v-if="!readonly" type="primary" :loading="submitting" @click="emit('save')">
        {{ saveText }}
      </el-button>
    </footer>
  </div>
</template>

<style scoped>
.form-page-shell__back {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  margin-bottom: var(--space-2);
  padding: 0;
}
</style>
