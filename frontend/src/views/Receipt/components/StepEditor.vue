<script setup lang="ts">
// 菜谱步骤编辑器：挂载在编辑弹窗内，只操作页面传入的表单对象
import ImageUpload from '@/components/ImageUpload/index.vue'
import type { ReceiptRow, StepRow } from '../model'

defineOptions({ name: 'StepEditor' })

const props = defineProps<{
  form: ReceiptRow
  editing: boolean
  readonly?: boolean
}>()

function stepList(target: ReceiptRow): StepRow[] {
  return Array.isArray(target._steps) ? target._steps : []
}

function currentIndex(target: ReceiptRow): number {
  const length = stepList(target).length
  return Math.max(0, Math.min(Number(target._stepIndex ?? 0), Math.max(0, length - 1)))
}

function addStep(target: ReceiptRow) {
  if (!Array.isArray(target._steps)) target._steps = []
  target._steps.push({ stepTitle: '', stepContent: '', durationSeconds: undefined, imageUrl: '' })
  target._stepIndex = target._steps.length - 1
}

function goStep(target: ReceiptRow, index: number) {
  target._stepIndex = index
}

function removeStep(target: ReceiptRow, index: number) {
  target._steps?.splice(index, 1)
  target._stepIndex = Math.max(0, Math.min(index, Math.max(0, (target._steps?.length ?? 1) - 1)))
}
</script>

<template>
  <div class="step-editor">
    <div class="step-editor__head">
      <span class="eyebrow">{{ editing ? 'EDIT SEQUENCE' : 'NEW SEQUENCE' }}</span>
      <span class="mono">共 {{ stepList(form).length }} 步 / 第 {{ currentIndex(form) + 1 }} 步</span>
    </div>
    <el-tabs v-model="form._stepIndex" class="step-editor__tabs" type="card">
      <el-tab-pane
        v-for="(step, index) in stepList(form)"
        :key="index"
        :label="`${String(index + 1).padStart(2, '0')} ${step.stepTitle || 'UNNAMED'}`"
        :name="index"
      />
    </el-tabs>
    <div v-if="stepList(form).length" class="step-editor__body">
      <el-form :model="stepList(form)[currentIndex(form)]" label-width="90px" :disabled="readonly">
        <el-form-item label="步骤标题">
          <el-input v-model="stepList(form)[currentIndex(form)].stepTitle" placeholder="步骤标题（可选）" />
        </el-form-item>
        <el-form-item label="步骤内容" required>
          <el-input v-model="stepList(form)[currentIndex(form)].stepContent" :rows="4" type="textarea" />
        </el-form-item>
        <el-form-item label="耗时（秒）">
          <el-input v-model="stepList(form)[currentIndex(form)].durationSeconds" :min="0" type="number" />
        </el-form-item>
        <el-form-item label="步骤图片">
          <ImageUpload v-model="stepList(form)[currentIndex(form)].imageUrl" :disabled="readonly" />
        </el-form-item>
      </el-form>
      <div class="step-editor__nav">
        <el-button :disabled="currentIndex(form) === 0" size="small"
                   @click="goStep(form, currentIndex(form) - 1)">← 上一步
        </el-button>
        <el-button v-if="!readonly" link type="danger" @click="removeStep(form, currentIndex(form))">删除本步</el-button>
        <el-button :disabled="currentIndex(form) >= stepList(form).length - 1" size="small" type="primary"
                   @click="goStep(form, currentIndex(form) + 1)">下一步 →
        </el-button>
      </div>
    </div>
    <el-empty v-else :image-size="60" description="暂无步骤" />
    <el-button v-if="!readonly" class="step-editor__add" @click="addStep(form)">＋ 添加步骤</el-button>
  </div>
</template>
