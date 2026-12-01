<script setup lang="ts">
/**
 * 菜谱详情兼容页：旧菜单数据把详情指向本路径。
 * 这里直接渲染与编辑页相同的表单页，由路由 meta.readonly 决定只读态，
 * 避免查看与编辑出现两套不同的展示。
 */
import ReceiptFormPage from '../Form/index.vue'

defineOptions({ name: 'ReceiptViewPage' })
</script>

<template>
  <ReceiptFormPage />
</template>
