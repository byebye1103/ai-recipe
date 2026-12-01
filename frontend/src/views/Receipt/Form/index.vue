<script setup lang="ts">
// 菜谱 新增 / 编辑页：详情加载步骤明细，提交时把步骤数组还原为链路载荷
import { page } from '@/api/modules'
import { useCrudForm } from '@/composables/useCrudForm'
import { validateRequired } from '@/composables/useCrudPage'
import { useDictOptions } from '@/composables/useDictOptions'
import { useToast } from '@/composables/useToast'
import ReceiptForm from '../components/ReceiptForm.vue'
import type { ReceiptRow, StepRow } from '../model'

const toast = useToast()
const dict = useDictOptions(['RECEIPT_DIFFICULTY', 'RECEIPT_STATUS'])
const STEP_PAGE_SIZE = 64

async function loadAllSteps(receiptId: string | number): Promise<StepRow[]> {
  const collected: StepRow[] = []
  let current = 1
  for (; ;) {
    const result = await page('/setup', {
      currentPage: current,
      pageSize: STEP_PAGE_SIZE,
      receiptId: String(receiptId),
    })
    const batch = (result.records ?? []) as StepRow[]
    collected.push(...batch)
    if (batch.length < STEP_PAGE_SIZE || current >= result.pages) break
    current += 1
  }
  return collected
}

const crud = useCrudForm<ReceiptRow>({
  path: '/receipt',
  backPath: '/receipt',
  defaultForm: () => ({
    difficulty: 1,
    servings: 1,
    _steps: [{ stepTitle: '', stepContent: '', durationSeconds: undefined, imageUrl: '' }],
    _stepIndex: 0,
  }),
  prepareDetail: async (data) => ({
    ...data,
    _steps: await loadAllSteps(data.id as string | number),
    _stepIndex: 0,
  }),
  validate: (form, editing) => validateRequired(form, [
    { key: 'title', label: '菜谱名称' },
  ], editing),
  transformPayload: (payload) => {
    const steps = (payload._steps as StepRow[] | undefined) ?? []
    delete payload._steps
    delete payload._stepIndex

    for (let i = 0; i < steps.length; i++) {
      if (!steps[i]?.stepContent) {
        toast.warning(`第 ${i + 1} 步内容不能为空`)
        throw Object.assign(new Error('步骤内容不能为空'), { code: 1 })
      }
    }

    const valid = steps.filter((step) => step.stepContent || step.stepTitle)
    let children: StepRow | null = null
    for (let i = valid.length - 1; i >= 0; i--) {
      children = {
        stepTitle: valid[i].stepTitle,
        stepContent: valid[i].stepContent,
        imageUrl: valid[i].imageUrl,
        durationSeconds: valid[i].durationSeconds || undefined,
        children,
      }
    }
    payload.children = children
    return payload
  },
})

const { form, errors, editing, readonly, loading, submitting, submit, back } = crud
</script>

<template>
  <FormPageShell
    :title="readonly ? '菜谱详情' : editing ? '编辑菜谱' : '新增菜谱'"
    :subtitle="editing ? `记录 ID：${form.id ?? ''}` : ''"
    wide
    :loading="loading"
    :readonly="readonly"
    :submitting="submitting"
    @back="back"
    @save="submit"
  >
    <ReceiptForm
      :form="form"
      :errors="errors"
      :editing="editing"
      :readonly="readonly"
      :difficulty-options="dict.optionsOf('RECEIPT_DIFFICULTY')"
      :status-options="dict.optionsOf('RECEIPT_STATUS')"
    />
  </FormPageShell>
</template>
